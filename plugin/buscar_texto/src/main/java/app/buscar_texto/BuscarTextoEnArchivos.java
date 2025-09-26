/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package app.buscar_texto;

/**
 *
 * @author jimmy
 */
/*
 * Plugin: Buscar texto en archivos .txt
 */

import app.api_plugin.Filtro;

import javax.swing.*;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class BuscarTextoEnArchivos implements Filtro {

    @Override
    public Object aplicarFiltro(File archivo) {
        // 1. Seleccionar archivo o directorio
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Seleccionar archivo o directorio");
        fileChooser.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);

        int resultado = fileChooser.showOpenDialog(null);
        if (resultado != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File seleccionado = fileChooser.getSelectedFile();

        // 2. Pedir palabra clave
        String palabra = JOptionPane.showInputDialog(null, "Ingrese la palabra a buscar:");
        if (palabra == null || palabra.isEmpty()) {
            return null;
        }

        // 3. Recopilar archivos de texto
        List<File> archivosTxt = new ArrayList<>();
        if (seleccionado.isDirectory()) {
            for (File f : seleccionado.listFiles()) {
                if (f.isFile() && f.getName().toLowerCase().endsWith(".txt")) {
                    archivosTxt.add(f);
                }
            }
        } else if (seleccionado.isFile() && seleccionado.getName().toLowerCase().endsWith(".txt")) {
            archivosTxt.add(seleccionado);
        } else {
            JOptionPane.showMessageDialog(null, "Debe seleccionar un archivo .txt o una carpeta que contenga .txt");
            return null;
        }

        // 4. Buscar coincidencias
        List<String> resultados = new ArrayList<>();
        for (File txt : archivosTxt) {
            try (BufferedReader br = new BufferedReader(new FileReader(txt))) {
                String linea;
                int numLinea = 1;
                while ((linea = br.readLine()) != null) {
                    if (linea.toLowerCase().contains(palabra.toLowerCase())) {
                        resultados.add("[" + txt.getName() + ":" + numLinea + "] " + linea);
                    }
                    numLinea++;
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        // 5. Guardar resultados en archivo
        File archivoResultados = new File(seleccionado.isDirectory() ? seleccionado : seleccionado.getParentFile(),
                "resultados_busqueda.txt");
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(archivoResultados))) {
            if (resultados.isEmpty()) {
                bw.write("No se encontraron coincidencias para: " + palabra);
            } else {
                bw.write("Coincidencias para: " + palabra + "\n\n");
                for (String r : resultados) {
                    bw.write(r + "\n");
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        JOptionPane.showMessageDialog(null, "Búsqueda finalizada. Resultados en: " + archivoResultados.getAbsolutePath());

        return archivoResultados; // 🔹 Se devuelve el archivo con resultados
    }

    @Override
    public String getNombre() {
        return "Filtro: Buscar texto en archivos";
    }

    @Override
    public String getTipo() {
        return "texto->busqueda";
    }
}