package app.core.gui;

import javax.sound.sampled.*;
import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class PanelGrabacion extends JDialog {

    private JButton botonIniciar, botonDetener;
    private TargetDataLine linea;
    private File archivoSalida;
    private Visualizador visualizador;

    private volatile boolean estaGrabando;
    private AudioFormat formatoAudio;
    private ByteArrayOutputStream bufferDeGrabacion;

    public PanelGrabacion(JFrame parent) {
        super(parent, "Grabador de Audio", true);
        setSize(500, 300);
        setLocationRelativeTo(parent);

        botonIniciar = new JButton("Iniciar Grabación");
        botonDetener = new JButton("Detener");
        botonDetener.setEnabled(false);

        botonIniciar.addActionListener(e -> iniciarGrabacion());
        botonDetener.addActionListener(e -> {
            File grabado = detenerGrabacion();
            if (grabado != null) {
                this.archivoSalida = grabado;
            }
        });

        JPanel controles = new JPanel();
        controles.add(botonIniciar);
        controles.add(botonDetener);

        visualizador = new Visualizador();

        setLayout(new BorderLayout());
        add(controles, BorderLayout.SOUTH);
        add(visualizador, BorderLayout.CENTER);
    }

    private void iniciarGrabacion() {
        try {
            float sampleRate = 44100.0F;
            int sampleSizeInBits = 16;
            int channels = 1; // Mono
            boolean signed = true;
            boolean bigEndian = false; // Corregido a false

        formatoAudio = new AudioFormat(sampleRate, sampleSizeInBits, channels, signed, bigEndian);
        
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, formatoAudio);

            if (!AudioSystem.isLineSupported(info)) {
                JOptionPane.showMessageDialog(this, "Micrófono no soportado.");
                return;
            }

            linea = (TargetDataLine) AudioSystem.getLine(info);
            linea.open(formatoAudio);
            linea.start();
            estaGrabando = true;

            if (linea.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gainControl = (FloatControl) linea.getControl(FloatControl.Type.MASTER_GAIN);
                gainControl.setValue(gainControl.getMaximum());
                System.out.println("Ganancia del micrófono establecida al máximo.");
            }

            Thread hiloGrabacion = new Thread(() -> {
                bufferDeGrabacion = new ByteArrayOutputStream();
                byte[] buffer = new byte[1024];
                try {
                    while (estaGrabando) {
                        int bytesRead = linea.read(buffer, 0, buffer.length);
                        if (bytesRead > 0) {
                            bufferDeGrabacion.write(buffer, 0, bytesRead);
                            // Llamada al método que causaba el error (ahora corregido)
                            visualizador.setSamples(buffer, bytesRead);
                            visualizador.repaint();
                        }
                    }
                    bufferDeGrabacion.flush();
                    bufferDeGrabacion.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
            hiloGrabacion.start();

            botonIniciar.setEnabled(false);
            botonDetener.setEnabled(true);

        } catch (LineUnavailableException ex) {
            ex.printStackTrace();
        }
    }

    private File detenerGrabacion() {
        if (linea != null) {
            estaGrabando = false;
            linea.stop();
            linea.close();
        }
        botonIniciar.setEnabled(true);
        botonDetener.setEnabled(false);

        try {
            File directorioDestino = new File("../local/audiosgrabados");
            if (!directorioDestino.exists()) {
                directorioDestino.mkdirs();
            }

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yy_HH-mm-ss");
            String fechaHora = LocalDateTime.now().format(formatter);
            String nombreFinal = "audio_" + fechaHora + ".wav";
            File archivoFinal = new File(directorioDestino, nombreFinal);

            byte[] audioData = bufferDeGrabacion.toByteArray();
            ByteArrayInputStream bais = new ByteArrayInputStream(audioData);
            AudioInputStream ais = new AudioInputStream(bais, formatoAudio, audioData.length / formatoAudio.getFrameSize());
            
            AudioSystem.write(ais, AudioFileFormat.Type.WAVE, archivoFinal);
            
            JOptionPane.showMessageDialog(this, "Grabación guardada en:\n" + archivoFinal.getAbsolutePath());
            return archivoFinal;

        } catch (IOException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error al guardar la grabación.", "Error", JOptionPane.ERROR_MESSAGE);
        }
        return null;
    }

    public File getArchivoGrabado() {
        return archivoSalida;
    }
    
    // --- CLASE INTERNA VISUALIZADOR (RESTAURADA) ---
    /**
     * Panel que dibuja barras de audio en tiempo real
     */
    private static class Visualizador extends JPanel {
        private byte[] samples;

        // Este es el método que faltaba
        public void setSamples(byte[] buffer, int length) {
            samples = new byte[length];
            System.arraycopy(buffer, 0, samples, 0, length);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (samples == null) return;

            Graphics2D g2 = (Graphics2D) g;
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(Color.BLUE);

            int mid = getHeight() / 2;
            int numBarras = 50;
            int barWidth = getWidth() / numBarras;
            int step = Math.max(1, samples.length / numBarras);

            for (int i = 0; i < numBarras; i++) {
                int index = i * step;
                if (index < samples.length - 1) {
                    int val = samples[index];
                    int barHeight = Math.abs(val) * (getHeight() / 128);
                    int x = i * barWidth;
                    int y = mid - barHeight / 2;
                    g2.fillRect(x, y, barWidth - 2, barHeight);
                }
            }
        }
    }
}