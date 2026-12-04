"""
Experimento 5 — Avaliação Empírica de ASR (faster-whisper small CPU INT8)
com Estudo de Ablação (Sem initial_prompt vs. Com initial_prompt de cardápio)
sobre os 5 áudios reais do projeto Comanda Falada (incluindo voz real do autor
com TalkBack ao fundo e áudio sob ruído acústico de bar).
"""

import json
import os
import re
import time
import unicodedata
import wave
from faster_whisper import WhisperModel

PASTA_AUDIOS = r"C:\topicos-em-ia\tec\audios"
SAIDA_JSON = r"C:\topicos-em-ia\exp\resultados_asr.json"

PROMPT_CARDAPIO = (
    "Cardápio de bar em Recife Pernambuco: Recife Antigo, música baixa, "
    "caldinho de feijão, suco de laranja natural, coca gelada, carne de sol com fritas, "
    "chopes gelados, chope gelado, macaxeira frita com queijo coalho."
)

# Referências faladas nos 5 áudios reais do repositório tec/audios/
CASOS_AUDIO = [
    {
        "arquivo": "audio1_busca_bar.wav",
        "cenario": "Busca de bar acústico (silêncio)",
        "referencia": "Quero um bar no Recife Antigo com música baixa e espaço tranquilo para conversar",
        "termos_chave": ["recife antigo", "musica baixa"]
    },
    {
        "arquivo": "audio2_pedido_direto.wav",
        "cenario": "Pedido direto (silêncio)",
        "referencia": "Vou querer uma porção de caldinho de feijão e um suco de laranja natural por favor",
        "termos_chave": ["caldinho de feijao", "suco de laranja"]
    },
    {
        "arquivo": "audio3_pedido_limpo.wav",
        "cenario": "Pedido composto limpo (controle sem ruído)",
        "referencia": "Me vê dois chopes gelados e uma porção de macaxeira frita com queijo coalho",
        "termos_chave": ["chopes gelados", "macaxeira frita com queijo coalho"]
    },
    {
        "arquivo": "audio3_pedido_ruido.wav",
        "cenario": "Mesmo pedido sob ruído acústico de bar",
        "referencia": "Me vê dois chopes gelados e uma porção de macaxeira frita com queijo coalho",
        "termos_chave": ["chopes gelados", "macaxeira frita com queijo coalho"]
    },
    {
        "arquivo": "audio_edson_pedido.wav",
        "cenario": "Voz real do autor (Edson Amorim) com TalkBack ao fundo",
        "referencia": "Olá solicito por gentileza uma coca gelada e uma porção de carne de sol com fritas",
        "termos_chave": ["coca gelada", "carne de sol com fritas"]
    }
]


def normalizar(texto: str) -> str:
    nfkd = unicodedata.normalize("NFKD", texto.lower())
    sem_acento = "".join(c for c in nfkd if not unicodedata.combining(c))
    limpo = re.sub(r"[^a-z0-9\s]", " ", sem_acento)
    return re.sub(r"\s+", " ", limpo).strip()


def calcular_wer(referencia: str, hipotese: str) -> float:
    ref = normalizar(referencia).split()
    hyp = normalizar(hipotese).split()
    if not ref:
        return 0.0
    dp = [[0] * (len(hyp) + 1) for _ in range(len(ref) + 1)]
    for i in range(len(ref) + 1):
        dp[i][0] = i
    for j in range(len(hyp) + 1):
        dp[0][j] = j
    for i in range(1, len(ref) + 1):
        for j in range(1, len(hyp) + 1):
            custo = 0 if ref[i - 1] == hyp[j - 1] else 1
            dp[i][j] = min(
                dp[i - 1][j] + 1,      # deleção
                dp[i][j - 1] + 1,      # inserção
                dp[i - 1][j - 1] + custo  # substituição
            )
    return round((dp[len(ref)][len(hyp)] / len(ref)) * 100.0, 2)


def duracao_wav_segundos(caminho: str) -> float:
    with wave.open(caminho, "rb") as wf:
        frames = wf.getnframes()
        rate = wf.getframerate()
        return round(frames / float(rate), 2)


def main():
    print("=" * 80)
    print("EXPERIMENTO 5 — ASR FASTER-WHISPER (ABLAÇÃO: SEM PROMPT vs. COM PROMPT)")
    print("=" * 80)

    t_load0 = time.perf_counter()
    modelo = WhisperModel("small", device="cpu", compute_type="int8")
    tempo_carga_s = round(time.perf_counter() - t_load0, 2)
    print(f"Modelo small (CPU INT8) carregado em {tempo_carga_s:.2f} s.\n")

    resultados = []
    for caso in CASOS_AUDIO:
        caminho = os.path.join(PASTA_AUDIOS, caso["arquivo"])
        duracao_s = duracao_wav_segundos(caminho)
        entrada = {
            "arquivo": caso["arquivo"],
            "cenario": caso["cenario"],
            "duracao_s": duracao_s,
            "referencia": caso["referencia"],
            "condicoes": {}
        }
        print(f"Áudio: {caso['arquivo']} ({duracao_s:.2f} s) — {caso['cenario']}")

        for nome_cond, prompt in [("sem_prompt", None), ("com_prompt", PROMPT_CARDAPIO)]:
            t0 = time.perf_counter()
            segs, info = modelo.transcribe(caminho, beam_size=5, language="pt", initial_prompt=prompt)
            texto = " ".join(s.text.strip() for s in segs).strip()
            tempo_s = round(time.perf_counter() - t0, 2)
            rtf = round(tempo_s / max(0.01, duracao_s), 2)
            wer = calcular_wer(caso["referencia"], texto)
            norm_hyp = normalizar(texto)
            termos_ok = sum(1 for t in caso["termos_chave"] if t in norm_hyp)
            termos_total = len(caso["termos_chave"])

            entrada["condicoes"][nome_cond] = {
                "transcricao": texto,
                "tempo_s": tempo_s,
                "rtf": rtf,
                "wer_pct": wer,
                "termos_chave_acertos": termos_ok,
                "termos_chave_total": termos_total
            }
            print(
                f"  [{nome_cond:10s}] tempo={tempo_s:5.2f}s | RTF={rtf:4.2f}x | "
                f"WER={wer:6.2f}% | termos={termos_ok}/{termos_total} | \"{texto}\""
            )
        resultados.append(entrada)

    # Médias comparativas
    def media(chave_cond, campo):
        vals = [r["condicoes"][chave_cond][campo] for r in resultados]
        return round(sum(vals) / len(vals), 2)

    resumo = {
        "modelo": "faster-whisper small (CPU INT8)",
        "tempo_carga_modelo_s": tempo_carga_s,
        "total_audios": len(resultados),
        "media_wer_sem_prompt_pct": media("sem_prompt", "wer_pct"),
        "media_wer_com_prompt_pct": media("com_prompt", "wer_pct"),
        "media_rtf_sem_prompt": media("sem_prompt", "rtf"),
        "media_rtf_com_prompt": media("com_prompt", "rtf"),
        "termos_sem_prompt_total": sum(r["condicoes"]["sem_prompt"]["termos_chave_acertos"] for r in resultados),
        "termos_com_prompt_total": sum(r["condicoes"]["com_prompt"]["termos_chave_acertos"] for r in resultados),
        "termos_possiveis": sum(r["condicoes"]["com_prompt"]["termos_chave_total"] for r in resultados),
        "casos": resultados
    }

    os.makedirs(os.path.dirname(SAIDA_JSON), exist_ok=True)
    with open(SAIDA_JSON, "w", encoding="utf-8") as f:
        json.dump(resumo, f, ensure_ascii=False, indent=2)

    print("\n--- RESUMO COMPARATIVO (ABLAÇÃO) ---")
    print(f"  WER médio SEM prompt: {resumo['media_wer_sem_prompt_pct']:.2f}% | COM prompt: {resumo['media_wer_com_prompt_pct']:.2f}%")
    print(f"  RTF médio SEM prompt: {resumo['media_rtf_sem_prompt']:.2f}x | COM prompt: {resumo['media_rtf_com_prompt']:.2f}x")
    print(f"  Termos-chave SEM prompt: {resumo['termos_sem_prompt_total']}/{resumo['termos_possiveis']} | COM prompt: {resumo['termos_com_prompt_total']}/{resumo['termos_possiveis']}")
    print(f">>> Resultados ASR salvos em: {SAIDA_JSON}")


if __name__ == "__main__":
    main()
