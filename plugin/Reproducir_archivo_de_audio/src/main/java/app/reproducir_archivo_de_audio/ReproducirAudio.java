package app.reproducir_archivo_de_audio;

import app.api_plugin.Filtro;

import javax.sound.sampled.*;
import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.FileInputStream;
import javazoom.jl.player.Player;

public class ReproducirAudio implements Filtro {

    @Override
    public Object aplicarFiltro(File archivo) {
        if (archivo == null || !archivo.exists()) {
            System.out.println("No se encontró el archivo de audio.");
            return null;
        }

        String nombre = archivo.getName().toLowerCase();
        Thread hiloReproduccion = null;

        if (nombre.endsWith(".wav")) {
            hiloReproduccion = new Thread(() -> reproducirWav(archivo));
        } else if (nombre.endsWith(".mp3")) {
            hiloReproduccion = new Thread(() -> reproducirMp3(archivo));
        } else {
            System.out.println("Formato no soportado: " + nombre);
            return null;
        }

        hiloReproduccion.start();

        try {
            hiloReproduccion.join(); // Espera a que termine la reproducción
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        return archivo;
    }

    private void reproducirWav(File archivo) {
    new Thread(() -> {
        try {
            AudioInputStream audioStream = AudioSystem.getAudioInputStream(archivo);
            AudioFormat formato = audioStream.getFormat();
            DataLine.Info info = new DataLine.Info(Clip.class, formato);

            Clip clip = (Clip) AudioSystem.getLine(info);
            clip.open(audioStream);

            mostrarProgreso(clip, archivo.getName(), (int) (clip.getMicrosecondLength() / 1_000_000));

            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                    try { audioStream.close(); } catch (Exception ignored) {}
                    System.out.println("Reproducción WAV finalizada.");
                }
            });

            clip.start();
            System.out.println("Reproduciendo WAV: " + archivo.getName());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }, "Hilo-ReproducirWAV").start();
}

private void reproducirMp3(File archivo) {
    new Thread(() -> {
        FileInputStream fis = null;
        Player player = null;
        try {
            fis = new FileInputStream(archivo);
            player = new Player(fis);

            mostrarProgresoIndeterminado(archivo.getName());

            System.out.println("Reproduciendo MP3: " + archivo.getName());
            player.play(); // bloqueante
            System.out.println("Reproducción MP3 finalizada.");
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try { if (player != null) player.close(); } catch (Exception ignored) {}
            try { if (fis != null) fis.close(); } catch (Exception ignored) {}
        }
    }, "Hilo-ReproducirMP3").start();
}


    private void mostrarProgreso(Clip clip, String nombreArchivo, int duracionSegundos) {
    SwingUtilities.invokeLater(() -> {
        JDialog dialog = new JDialog((Frame) null, "Reproduciendo: " + nombreArchivo, false);
        dialog.setSize(400, 100);
        dialog.setLocationRelativeTo(null);

        int duracionMilisegundos = duracionSegundos * 1000;
        JProgressBar progressBar = new JProgressBar(0, duracionMilisegundos);
        progressBar.setStringPainted(true);

        dialog.add(progressBar, BorderLayout.CENTER);
        dialog.setVisible(true);

        new Thread(() -> {
            while (clip.isOpen() && clip.isRunning()) {
                int milisegundos = (int) (clip.getMicrosecondPosition() / 1000);
                progressBar.setValue(milisegundos);
                progressBar.setString(String.format("%.2f s / %d s",
                        milisegundos / 1000.0, duracionSegundos));
                try {
                    Thread.sleep(20); // actualización mucho más fluida
                } catch (InterruptedException ignored) {}
            }
            dialog.dispose();
        }, "Hilo-ProgresoWAV").start();
    });
}

    private void mostrarProgresoIndeterminado(String nombreArchivo) {
        SwingUtilities.invokeLater(() -> {
            JDialog dialog = new JDialog((Frame) null, "Reproduciendo: " + nombreArchivo, false);
            dialog.setSize(400, 100);
            dialog.setLocationRelativeTo(null);

            JProgressBar progressBar = new JProgressBar();
            progressBar.setIndeterminate(true);
            progressBar.setString("Reproduciendo...");
            progressBar.setStringPainted(true);

            dialog.add(progressBar, BorderLayout.CENTER);
            dialog.setVisible(true);

            new Thread(() -> {
                try {
                    // Espera aproximada mientras dure la reproducción
                    Thread.sleep(5000);
                } catch (InterruptedException ignored) {}
                dialog.dispose();
            }, "Hilo-CerrarMP3").start();
        });
    }

    @Override
    public String getNombre() {
        return "Reproducir archivo de audio";
    }

    @Override
    public String getTipo() {
        return "audio";
    }
}
