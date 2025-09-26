/*
 * Plugin: Listar archivos desde BD H2
 */
package app.listar_archivos_desde_bdh2;

import app.api_plugin.Filtro;

import java.io.File;
import java.io.FileOutputStream;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ListarArchivosBD implements Filtro {

    private static final String JDBC_URL = "jdbc:h2:./data/archivos";
    private static final String USER = "sa";
    private static final String PASSWORD = "";

    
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
    
    @Override
    public Object aplicarFiltro(File archivo) {
        // Devuelve la lista de metadatos (id + nombre)
        return listarArchivos();
    }

    @Override
    public String getNombre() {
        return "Listar archivos guardados en base de datos";
    }

    @Override
    public String getTipo() {
        return "utilidad";
    }

    /**
     * Implementación del nuevo método del API Filtro
     * Convierte un ArchivoDTO en un File real obtenido de la BD.
     */
    @Override
    public File resolverElemento(Object o) {
        if (o instanceof ArchivoDTO dto) {
            return obtenerArchivoPorId(dto.getId());
        }
        return null;
    }

    /**
     * Devuelve la lista de archivos (solo id y nombre)
     */
    public List<ArchivoDTO> listarArchivos() {
        List<ArchivoDTO> archivos = new ArrayList<>();

        try (Connection conn = DriverManager.getConnection(JDBC_URL, USER, PASSWORD);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id, nombre FROM archivos")) {

            while (rs.next()) {
                archivos.add(new ArchivoDTO(rs.getLong("id"), rs.getString("nombre")));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return archivos;
    }

    /**
     * Recupera un archivo completo de la BD y lo guarda como archivo temporal
     */
    public File obtenerArchivoPorId(long id) {
        File tempFile = null;

        try (Connection conn = DriverManager.getConnection(JDBC_URL, USER, PASSWORD);
             PreparedStatement ps = conn.prepareStatement("SELECT nombre, contenido FROM archivos WHERE id = ?")) {

            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String nombre = rs.getString("nombre");
                    Blob blob = rs.getBlob("contenido");

                    tempFile = File.createTempFile("h2file_", "_" + nombre);
                    try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                        fos.write(blob.getBytes(1, (int) blob.length()));
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return tempFile;
    }

    /**
     * DTO simple con id y nombre
     */
    public static class ArchivoDTO {
        private final long id;
        private final String nombre;

        public ArchivoDTO(long id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }

        public long getId() {
            return id;
        }

        public String getNombre() {
            return nombre;
        }

        @Override
        public String toString() {
            return nombre; // para que se muestre en JList
        }
    }
}
