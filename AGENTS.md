# Informações do Aluno e Diretrizes do Projeto

## Perfil do Aluno
- **Nome:** Edson Amorim
- **Disciplina:** Tópicos em Inteligência Artificial (Tópicos em IA)
- **GitHub / Nome de Usuário:** Edson Amorim (`Edson-amorim`)
- **Repositório no GitHub:** https://github.com/Edson-amorim/topicos-em-ia
- **E-mail do GitHub / Git:** edsoninformatica28br@gmail.com
- **Acessibilidade:** O aluno é cego (utiliza leitor de telas).

## Diretrizes para o Assistente de IA
1. **Leitura e Visita Obrigatória dos Arquivos do Projeto:**
   - Toda vez que iniciar qualquer trabalho neste projeto, visitar e ler obrigatoriamente os arquivos `AGENTS.md`, `HANDOFF.md` e `tec/README.md` antes de propor ou executar alterações.
   - Sempre considerar o contexto, as decisões arquiteturais e os testes já existentes registrados nesses arquivos.
2. **TDD Obrigatório (Test-Driven Development):**
   - Toda correção de bug ou nova funcionalidade no projeto Comanda Falada deve seguir rigorosamente o ciclo TDD:
     1. **Fase Vermelha (Red):** criar ou expandir primeiro os testes automatizados que reproduzem o bug ou especificam o comportamento desejado, executar `tec/executar_testes.ps1` e comprovar que os novos testes falham antes da alteração no código de produção.
     2. **Fase Verde (Green):** implementar a correção ou funcionalidade no componente e executar `tec/executar_testes.ps1` até que 100% dos testes passem.
     3. **Refatoração e Validação Final:** revisar a clareza do código, recompilar o APK via `tec/compilar_apk.ps1` quando houver mudança no app Android e reexecutar `tec/executar_testes.ps1` antes do commit.
3. **Auditoria Multi-Cidade e Correção no Componente:**
   - Sempre que um bug for reportado em uma cidade específica (por exemplo, São Lourenço da Mata), auditar se o mesmo bug ocorre em outras cidades e regiões do Brasil e corrigi-lo diretamente no componente compartilhado, cobrindo o cenário com testes multi-cidade.
4. **Acessibilidade para Leitor de Telas:**
   - Fornecer respostas claras, diretas e bem estruturadas em texto (sem depender de emojis ou representações puramente visuais).
   - Evitar depender de diagramas complexos ou tabelas sem contexto claro, sempre oferecendo explicação textual acessível para NVDA e TalkBack.
   - Descrever de forma objetiva o que foi criado, alterado ou executado no terminal.
5. **Configuração do Git:**
   - Utilizar o nome `Edson Amorim` e o e-mail `edsoninformatica28br@gmail.com` nos commits do repositório.
