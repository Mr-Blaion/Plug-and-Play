/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package app.api_plugin;

/**
 *
 * @author jimmy
 */

import java.io.File;
import javax.swing.JTextArea;

public class FiltroManager {

    private static File archivoActual;
    private static JTextArea infoTextArea;
    private static JTextArea textoArchivoTextArea; 

    /**
     * Establece la referencia al JTextArea donde se mostrará el texto transcrito.
     * @param textArea El JTextArea 'JTextArea_text_archivo' de la interfaz.
     */
    public static void setTextoArchivoTextArea(JTextArea textArea) {
        textoArchivoTextArea = textArea;
    }

    /**
     * Muestra el texto transcrito en el JTextArea designado.
     * @param texto El texto a mostrar.
     */
    public static void setTextoObtenido(String texto) {
        if (textoArchivoTextArea != null) {
            textoArchivoTextArea.setText(texto);
        }
    }
    
    // --- Métodos existentes (sin cambios) ---
    public static void setInfoTextArea(JTextArea textArea) {
        infoTextArea = textArea;
    }

    public static void setInfo(String mensaje) {
        if (infoTextArea != null) {
            infoTextArea.setText(mensaje);
        }
    }

    public static File getArchivoActual() {
        return archivoActual;
    }

    public static void setArchivoActual(File archivo) {
        archivoActual = archivo;
    }
}