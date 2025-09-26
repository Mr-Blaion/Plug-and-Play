/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package app.persistir_archivo;

/**
 *
 * @author jimmy
 */


import app.api_plugin.Filtro;

import java.io.File;
import java.io.FileInputStream;
import java.sql.*;

public class PersistirArchivo implements Filtro {

    private static final String JDBC_URL = "jdbc:h2:./data/archivos"; 
    // Esto crea/usa archivo en ./data/mibasedatos.mv.db

    static {
    try {
        // Forzamos a que se cargue el driver de H2
        Class.forName("org.h2.Driver");
        System.out.println("Driver H2 cargado correctamente.");
    } catch (ClassNotFoundException e) {
        e.printStackTrace();
        throw new RuntimeException("No se pudo cargar el driver H2", e);
    }
}

    
    static {
        try (Connection conn = DriverManager.getConnection(JDBC_URL, "sa", "");
             Statement stmt = conn.createStatement()) {
            // Crear tabla si no existe
            stmt.execute("CREATE TABLE IF NOT EXISTS archivos (" +
                    "id IDENTITY PRIMARY KEY, " +
                    "nombre VARCHAR(255), " +
                    "tipo VARCHAR(50), " +
                    "contenido BLOB, " +
                    "fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public Object aplicarFiltro(File archivo) {
        if (archivo == null || !archivo.exists()) {
            System.out.println("No se encontró el archivo para persistir.");
            return null;
        }

        try (Connection conn = DriverManager.getConnection(JDBC_URL, "sa", "");
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO archivos (nombre, tipo, contenido) VALUES (?, ?, ?)")) {

            ps.setString(1, archivo.getName());
            ps.setString(2, getTipo()); // usamos el tipo definido en el plugin

            try (FileInputStream fis = new FileInputStream(archivo)) {
                ps.setBinaryStream(3, fis, (int) archivo.length());
                ps.executeUpdate();
            }

            System.out.println("Archivo persistido en la base de datos: " + archivo.getName());

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }

        return archivo;
    }

    @Override
    public String getNombre() {
        return "Persistir archivo en base de datos";
    }

    @Override
    public String getTipo() {
        return "persistencia";
    }
}
