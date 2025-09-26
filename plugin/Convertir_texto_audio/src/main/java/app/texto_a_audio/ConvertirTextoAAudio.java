package app.texto_a_audio;

import app.api_plugin.Filtro;
import app.api_plugin.FiltroManager;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.swing.JOptionPane;

// Importaciones para MaryTTS
import marytts.LocalMaryInterface;
import marytts.MaryInterface;
import marytts.exceptions.MaryConfigurationException;
import marytts.exceptions.SynthesisException;

public class ConvertirTextoAAudio implements Filtro {

    // Nombre de la voz en español de MaryTTS
    private static final String VOICE_NAME = "dfki-pavoque-hsmm";

    @Override
    public Object aplicarFiltro(File archivo) {
        if (archivo == null || !archivo.exists() || !archivo.getName().toLowerCase().endsWith(".txt")) {
            JOptionPane.showMessageDialog(null, "Por favor, selecciona un archivo de texto (.txt) válido.", "Archivo no válido", JOptionPane.ERROR_MESSAGE);
            return null;
        }

        try {
            String texto = Files.readString(archivo.toPath());
            if (texto.trim().isEmpty()) {
                FiltroManager.setInfo("El archivo de texto está vacío.");
                return null;
            }

            // 1. Inicializar MaryTTS
            MaryInterface marytts = new LocalMaryInterface();
            
            // 2. Seleccionar la voz en español
            marytts.setVoice(VOICE_NAME);

            // 3. Preparar el archivo de salida
            File directorioDestino = new File("local/audios_generados");
            if (!directorioDestino.exists()) {
                directorioDestino.mkdirs();
            }
            String nombreAudio = archivo.getName().replaceAll("(?i)\\.txt$", ".wav");
            File archivoAudioSalida = new File(directorioDestino, nombreAudio);

            // 4. Sintetizar el texto a un flujo de audio
            try (AudioInputStream audio = marytts.generateAudio(texto)) {
                // 5. Escribir el flujo de audio a un archivo .wav
                AudioSystem.write(audio, AudioFileFormat.Type.WAVE, archivoAudioSalida);
            }

            String mensaje = "Archivo de audio generado en:\n" + archivoAudioSalida.getAbsolutePath();
            FiltroManager.setInfo(mensaje);

            // 6. Devolver el nuevo archivo de audio
            return archivoAudioSalida;

        } catch (IOException | MaryConfigurationException | SynthesisException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Error al generar el audio: " + e.getMessage(), "Error de TTS", JOptionPane.ERROR_MESSAGE);
        }
        return null;
    }

    @Override
    public String getNombre() {
        return "Convertir texto a audio (Español)";
    }

    @Override
    public String getTipo() {
        return "tts";
    }
    
    @Override
    public File resolverElemento(Object elemento) {
        return null;
    }
}