/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package app.obtener_texto_del_audio;

/**
 *
 * @author jimmy
 */

import app.api_plugin.Filtro;
import app.api_plugin.FiltroManager; // Usar el gestor para consistencia
import org.json.JSONObject; // Importar la clase para parsear JSON
import org.vosk.Model;
import org.vosk.Recognizer;


import javax.sound.sampled.*;
import javax.swing.JOptionPane;
import java.io.*;

/**
 * Filtro para transcribir un archivo de audio (.wav) a texto utilizando el
 * modelo VOSK de forma offline.
 */
public class TranscribirAudio implements Filtro {

    private static Model model;
    private static boolean isModelLoaded = false;

    /**
     * Bloque estático para cargar el modelo VOSK una sola vez al iniciar.
     */
    static {
        try {
            File modelPath = new File("../../model"); // Asume que 'model' está junto a 'Jars/'

            if (modelPath.exists() && modelPath.isDirectory()) {
                System.out.println("Cargando modelo VOSK desde: " + modelPath.getCanonicalPath());
                model = new Model(modelPath.getCanonicalPath());
                isModelLoaded = true;
            } else {
                System.err.println("Error Crítico: La carpeta 'model' no se encontró."+ modelPath.getCanonicalPath());
            }
        } catch (Exception e) {
            System.err.println("Ocurrió una excepción grave al cargar el modelo VOSK.");
            e.printStackTrace();
        }
    }

    @Override
    public File aplicarFiltro(File archivo) { // El método debe devolver File, no Object
        if (!isModelLoaded) {
            JOptionPane.showMessageDialog(null, "El modelo de VOSK no se ha cargado.", "Error de Modelo", JOptionPane.ERROR_MESSAGE);
            return null;
        }

        // en lugar de usar FiltroManager.getArchivoActual().
        if (archivo == null || !archivo.exists() || !archivo.getName().toLowerCase().endsWith(".wav")) {
            JOptionPane.showMessageDialog(null, "Por favor, selecciona un archivo de audio (.wav) válido.", "Archivo no válido", JOptionPane.ERROR_MESSAGE);
            return null;
        }

        try {
            float sampleRate = AudioSystem.getAudioInputStream(archivo).getFormat().getSampleRate();

            try (InputStream ais = new BufferedInputStream(new FileInputStream(archivo));
                 Recognizer recognizer = new Recognizer(model, (int) sampleRate)) {

                byte[] buffer = new byte[4096];
                int bytesRead;

                while ((bytesRead = ais.read(buffer)) >= 0) {
                    recognizer.acceptWaveForm(buffer, bytesRead);
                }

                String jsonResult = recognizer.getFinalResult();
                JSONObject jsonObject = new JSONObject(jsonResult);
                String textoTranscrito = jsonObject.getString("text");

                if (textoTranscrito.trim().isEmpty()) {
                    FiltroManager.setInfo("No se pudo detectar texto en el audio.");
                    return null;
                }

                return guardarTextoEnArchivo(archivo, textoTranscrito);
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Error al procesar el archivo de audio.", "Error de Transcripción", JOptionPane.ERROR_MESSAGE);
        }
        return null;
    }

    private File guardarTextoEnArchivo(File archivoOriginal, String texto) throws IOException {
        // 1. Definir la carpeta de destino
        File directorioDestino = new File("../local/textos_Transcritos");

        // 2. Crear la carpeta si no existe
        if (!directorioDestino.exists()) {
            directorioDestino.mkdirs(); // mkdirs() crea las carpetas padres si es necesario
        }

        // 3. Construir la ruta del nuevo archivo
        String nombreArchivoTxt = archivoOriginal.getName().replaceAll("(?i)\\.wav$", ".txt");
        File archivoTexto = new File(directorioDestino, nombreArchivoTxt);

        // --- FIN DE LA MODIFICACIÓN ---

        try (FileWriter writer = new FileWriter(archivoTexto)) {
            writer.write(texto);
        }

        String mensaje = "Transcripción completada y guardada en:\n" + archivoTexto.getAbsolutePath();
        System.out.println(mensaje);
        
        FiltroManager.setInfo(mensaje);
        FiltroManager.setTextoObtenido(texto);

        return archivoTexto;
    }

    @Override
    public String getNombre() {
        return "Obtener texto del archivo de Audio";
    }

    @Override
    public String getTipo() {
        return "transcripcion";
    }
}