package br.ufrpe.comandafalada;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.Camera;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.zxing.qrcode.QRCodeReader;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Leitor de QR Code Pix Acessível com Câmera Real (100% offline via ZXing Core).
 * Projetado especificamente para autonomia de pessoas cegas (TalkBack):
 * - Autofoco contínuo + botão grande para ligar/desligar lanterna em bares com pouca luz;
 * - Feedback sonoro (ToneGenerator) e vibração tátil (Vibrator) na detecção;
 * - Live Region acessível orientando a distância de enquadramento;
 * - Decodificação em thread de background sem travar a interface e liberação segura da câmera.
 */
@SuppressWarnings("deprecation")
public class LeitorQrPixActivity extends Activity implements SurfaceHolder.Callback, Camera.PreviewCallback {

    public static final String EXTRA_QR_TEXTO = "extra_qr_texto";
    public static final String EXTRA_VALOR_COMANDA_CENTAVOS = "extra_valor_comanda_centavos";
    private static final int REQ_PERMISSAO_CAMERA = 501;

    private SurfaceView surfacePreview;
    private TextView tvStatusLeitorQr;
    private Button btnLanternaQr;
    private Camera camera;
    private boolean lanternaAtiva = false;
    private boolean leituraConcluida = false;
    private long ultimoProcessamentoMs = 0L;

    private final AtomicBoolean decodificandoFrame = new AtomicBoolean(false);
    private final ExecutorService executorDecodificacao = Executors.newSingleThreadExecutor();
    private final Handler handlerUi = new Handler(Looper.getMainLooper());
    private final QRCodeReader marcadorZxing = new QRCodeReader();
    private ToneGenerator toneGenerator;

    private final Runnable runnableOrientacaoPeriodica = new Runnable() {
        @Override
        public void run() {
            if (leituraConcluida || isFinishing() || isDestroyed()) return;
            emitirBipeBuscaSuave();
            if (tvStatusLeitorQr != null) {
                tvStatusLeitorQr.setText("Procurando QR Code Pix. Mantenha o celular firme a cerca de 20 centímetros da maquininha ou placa.");
            }
            handlerUi.postDelayed(this, 6000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(Color.parseColor("#0B1120"));
        raiz.setPadding(24, 24, 24, 24);

        TextView tvTitulo = new TextView(this);
        tvTitulo.setText("Leitor Acessível de QR Code Pix");
        tvTitulo.setTextColor(Color.parseColor("#FDE047"));
        tvTitulo.setTextSize(20f);
        tvTitulo.setPadding(8, 8, 8, 12);
        if (Build.VERSION.SDK_INT >= 28) {
            tvTitulo.setAccessibilityHeading(true);
        }
        raiz.addView(tvTitulo);

        tvStatusLeitorQr = new TextView(this);
        tvStatusLeitorQr.setText("Preparando câmera para ler o QR Code Pix. Aponte a cerca de 20 centímetros da maquininha ou placa.");
        tvStatusLeitorQr.setTextColor(Color.WHITE);
        tvStatusLeitorQr.setTextSize(15f);
        tvStatusLeitorQr.setPadding(16, 14, 16, 14);
        tvStatusLeitorQr.setBackgroundColor(Color.parseColor("#16223C"));
        tvStatusLeitorQr.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        raiz.addView(tvStatusLeitorQr);

        surfacePreview = new SurfaceView(this);
        LinearLayout.LayoutParams lpSurface = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
        );
        lpSurface.setMargins(0, 16, 0, 16);
        surfacePreview.setLayoutParams(lpSurface);
        surfacePreview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        surfacePreview.getHolder().addCallback(this);
        raiz.addView(surfacePreview);

        LinearLayout barraBotoes = new LinearLayout(this);
        barraBotoes.setOrientation(LinearLayout.HORIZONTAL);
        barraBotoes.setGravity(Gravity.CENTER);

        btnLanternaQr = new Button(this);
        btnLanternaQr.setText("Ligar Lanterna");
        btnLanternaQr.setAllCaps(false);
        btnLanternaQr.setTextColor(Color.WHITE);
        btnLanternaQr.setBackgroundColor(Color.parseColor("#1D4ED8"));
        btnLanternaQr.setMinHeight(140);
        LinearLayout.LayoutParams lpBtn1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lpBtn1.setMargins(0, 0, 12, 0);
        btnLanternaQr.setLayoutParams(lpBtn1);
        btnLanternaQr.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alternarLanterna();
            }
        });
        barraBotoes.addView(btnLanternaQr);

        Button btnCancelar = new Button(this);
        btnCancelar.setText("Cancelar e Voltar");
        btnCancelar.setAllCaps(false);
        btnCancelar.setTextColor(Color.WHITE);
        btnCancelar.setBackgroundColor(Color.parseColor("#991B1B"));
        btnCancelar.setMinHeight(140);
        LinearLayout.LayoutParams lpBtn2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lpBtn2.setMargins(12, 0, 0, 0);
        btnCancelar.setLayoutParams(lpBtn2);
        btnCancelar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setResult(RESULT_CANCELED);
                finish();
            }
        });
        barraBotoes.addView(btnCancelar);

        raiz.addView(barraBotoes);
        setContentView(raiz);

        try {
            toneGenerator = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85);
        } catch (Exception ignored) {
            toneGenerator = null;
        }

        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_PERMISSAO_CAMERA);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERMISSAO_CAMERA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                iniciarCameraSegura(surfacePreview.getHolder());
            } else {
                if (tvStatusLeitorQr != null) {
                    tvStatusLeitorQr.setText("Permissão de câmera negada. Você também pode usar Conferir Pix Colado ou informar a chave Pix.");
                }
            }
        }
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            iniciarCameraSegura(holder);
        }
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        if (camera == null && checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            iniciarCameraSegura(holder);
        }
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        liberarCameraComSeguranca();
    }

    private void iniciarCameraSegura(SurfaceHolder holder) {
        if (camera != null || holder == null) return;
        try {
            camera = Camera.open();
            if (camera == null) {
                tvStatusLeitorQr.setText("Não foi possível acessar a câmera traseira neste aparelho.");
                return;
            }
            camera.setDisplayOrientation(90);
            Camera.Parameters params = camera.getParameters();
            List<String> modosFoco = params.getSupportedFocusModes();
            if (modosFoco != null) {
                if (modosFoco.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE)) {
                    params.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
                } else if (modosFoco.contains(Camera.Parameters.FOCUS_MODE_AUTO)) {
                    params.setFocusMode(Camera.Parameters.FOCUS_MODE_AUTO);
                }
            }
            camera.setParameters(params);
            camera.setPreviewDisplay(holder);
            camera.setPreviewCallback(this);
            camera.startPreview();

            int valorCentavos = getIntent().getIntExtra(EXTRA_VALOR_COMANDA_CENTAVOS, 0);
            String extraValor = valorCentavos > 0
                    ? (" Comanda atual: " + ComandaPixUtilitarios.formatarMoedaCentavos(valorCentavos) + ".")
                    : "";
            tvStatusLeitorQr.setText("Câmera pronta para ler QR Code Pix." + extraValor + " Aponte devagar para a maquininha ou placa.");
            handlerUi.postDelayed(runnableOrientacaoPeriodica, 5000L);
        } catch (Exception e) {
            tvStatusLeitorQr.setText("Erro ao iniciar a câmera: " + e.getMessage());
            liberarCameraComSeguranca();
        }
    }

    private void alternarLanterna() {
        if (camera == null) return;
        try {
            Camera.Parameters params = camera.getParameters();
            List<String> modosFlash = params.getSupportedFlashModes();
            if (modosFlash != null && modosFlash.contains(Camera.Parameters.FLASH_MODE_TORCH)) {
                lanternaAtiva = !lanternaAtiva;
                params.setFlashMode(lanternaAtiva ? Camera.Parameters.FLASH_MODE_TORCH : Camera.Parameters.FLASH_MODE_OFF);
                camera.setParameters(params);
                btnLanternaQr.setText(lanternaAtiva ? "Desligar Lanterna" : "Ligar Lanterna");
                tvStatusLeitorQr.setText(lanternaAtiva ? "Lanterna ligada para iluminar o QR Code." : "Lanterna desligada.");
            } else {
                tvStatusLeitorQr.setText("Lanterna indisponível nesta câmera.");
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onPreviewFrame(final byte[] data, Camera cam) {
        if (leituraConcluida || data == null || cam == null) return;
        long agora = System.currentTimeMillis();
        if (agora - ultimoProcessamentoMs < 240L) return;
        if (!decodificandoFrame.compareAndSet(false, true)) return;
        ultimoProcessamentoMs = agora;

        final int largura;
        final int altura;
        try {
            Camera.Size size = cam.getParameters().getPreviewSize();
            largura = size.width;
            altura = size.height;
        } catch (Exception e) {
            decodificandoFrame.set(false);
            return;
        }

        final byte[] copia = new byte[data.length];
        System.arraycopy(data, 0, copia, 0, data.length);

        executorDecodificacao.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    marcadorZxing.reset();
                    final String textoQr = AssistentePagamentoPixIA.decodificarQrDeLuminancia(copia, largura, altura);
                    if (textoQr != null && !textoQr.isEmpty() && !leituraConcluida) {
                        leituraConcluida = true;
                        handlerUi.post(new Runnable() {
                            @Override
                            public void run() {
                                emitirConfirmacaoSonoraETatil();
                                liberarCameraComSeguranca();
                                Intent res = new Intent();
                                res.putExtra(EXTRA_QR_TEXTO, textoQr);
                                setResult(RESULT_OK, res);
                                finish();
                            }
                        });
                    }
                } finally {
                    decodificandoFrame.set(false);
                }
            }
        });
    }

    private void emitirBipeBuscaSuave() {
        try {
            if (toneGenerator != null) {
                toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 80);
            }
        } catch (Exception ignored) {
        }
    }

    private void emitirConfirmacaoSonoraETatil() {
        try {
            if (toneGenerator != null) {
                toneGenerator.startTone(ToneGenerator.TONE_PROP_ACK, 220);
            }
        } catch (Exception ignored) {
        }
        try {
            Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= 26) {
                    vib.vibrate(VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    vib.vibrate(180L);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void liberarCameraComSeguranca() {
        handlerUi.removeCallbacks(runnableOrientacaoPeriodica);
        if (camera != null) {
            try {
                camera.setPreviewCallback(null);
                camera.stopPreview();
            } catch (Exception ignored) {
            }
            try {
                camera.release();
            } catch (Exception ignored) {
            }
            camera = null;
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        liberarCameraComSeguranca();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        liberarCameraComSeguranca();
        try {
            if (toneGenerator != null) {
                toneGenerator.release();
                toneGenerator = null;
            }
        } catch (Exception ignored) {
        }
        try {
            executorDecodificacao.shutdownNow();
        } catch (Exception ignored) {
        }
    }
}
