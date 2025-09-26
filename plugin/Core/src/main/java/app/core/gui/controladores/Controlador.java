package app.core.gui.controladores;

import app.core.gui.PanelGrabacion;
import app.api_plugin.Filtro;
import app.core.gui.Main;

import javax.swing.*;
import java.awt.Component;
import java.awt.FlowLayout;
import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.*;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

public class Controlador {
    
    private final Main mainFrame;
    private File archivo;

    private final List<Filtro> filtrosCargados = new ArrayList<>();
    private final List<File> jarsCargados = new ArrayList<>();
    private final ButtonGroup grupoFiltros = new ButtonGroup();

    // Panel dinámico para mostrar archivos de audio cargados o listas desde filtros
    private final JPanel panelArchivos = new JPanel();
    private JList<?> listaMostrada;
    
    
    public Controlador(Main mainFrame) {
        this.mainFrame = mainFrame;

        // Layout vertical para los filtros
        getPanelFiltros().setLayout(new BoxLayout(getPanelFiltros(), BoxLayout.Y_AXIS));

        // Layout vertical para la zona de resultados (archivos/listas)
        panelArchivos.setLayout(new BoxLayout(panelArchivos, BoxLayout.Y_AXIS));
        
    }

    // --- Métodos privados para acceder a los componentes del Main ---
    private JPanel getPanelFiltros() {
        return mainFrame.getjPanel_filtros();
    }

    private JScrollPane getScrollArchivos() {
        return mainFrame.getjScrollPane_archivos_audio();
    }
    private JPanel getPanelArchivoActual (){
        return mainFrame.getjPanel_archvio_actual();
    }
    


    // --- Lógica de la aplicación ---

    public void abrirGrabador() {
    PanelGrabacion grabador = new PanelGrabacion(mainFrame);
    grabador.setVisible(true);

    File archivoGrabado = grabador.getArchivoGrabado();
    if (archivoGrabado != null && archivoGrabado.exists()) {
        
        // --- INICIO DE LA MODIFICACIÓN ---

        // 1. Si se estaba mostrando una lista de la BD, se limpia su selección.
        //    Esto asegura que el foco pase visualmente al nuevo archivo grabado.
        if (listaMostrada != null) {
            listaMostrada.clearSelection();
        }

        // 2. Se establece el archivo grabado como el archivo activo. (Funcionalidad que ya tenías)
        this.archivo = archivoGrabado;
        
        // 3. Se actualiza la interfaz para mostrar el nombre del nuevo archivo. (Funcionalidad que ya tenías)
        mostrarArchivoEnPanel(archivoGrabado);
        mainFrame.getjTextArea_salida_mensajes().setText("Archivo grabado y seleccionado: " + archivoGrabado.getName());
        
        // --- FIN DE LA MODIFICACIÓN ---
    }
}
    

    public void cargarFiltros() {
        JFileChooser fileChooser = new JFileChooser(new File(".."));
        fileChooser.setDialogTitle("Seleccionar filtros (.jar)");
        fileChooser.setMultiSelectionEnabled(true);
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Archivos JAR", "jar"));

        int resultado = fileChooser.showOpenDialog(mainFrame);
        if (resultado == JFileChooser.APPROVE_OPTION) {
            File[] archivos = fileChooser.getSelectedFiles();
            for (File archivo : archivos) {
                if (!jarsCargados.contains(archivo)) {
                    jarsCargados.add(archivo);
                    cargarFiltrosDesdeJar(archivo);
                }
            }
        }
    }

    private void cargarFiltrosDesdeJar(File archivoJar) {
        try {
            URL url = archivoJar.toURI().toURL();
            URLClassLoader classLoader = new URLClassLoader(new URL[]{url}, getClass().getClassLoader());

            try (JarFile jarFile = new JarFile(archivoJar)) {
                Enumeration<JarEntry> entradas = jarFile.entries();
                while (entradas.hasMoreElements()) {
                    JarEntry entrada = entradas.nextElement();
                    String nombreArchivo = entrada.getName();

                    if (nombreArchivo.endsWith(".class")) {
                        String nombreClase = nombreArchivo.replace("/", ".").replace(".class", "");
                        try {
                            Class<?> clase = classLoader.loadClass(nombreClase);

                            if (Filtro.class.isAssignableFrom(clase) && !clase.isInterface()) {
                                Filtro filtro = (Filtro) clase.getDeclaredConstructor().newInstance();

                                if (filtrosCargados.stream().noneMatch(f -> f.getNombre().equals(filtro.getNombre()))) {
                                    filtrosCargados.add(filtro);
                                    agregarFiltroAlListado(filtro);
                                    System.out.println("Filtro cargado: " + filtro.getNombre());
                                }
                            }
                        } catch (Throwable e) {
                            System.err.println("No se pudo cargar clase: " + nombreClase + " -> " + e.getMessage());
                        }
                    }
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(mainFrame, "Error al cargar JAR: " + archivoJar.getName() + "\n" + e.getMessage());
            e.printStackTrace();
        }
    }

    private void agregarFiltroAlListado(Filtro filtro) {
        JRadioButton radio = new JRadioButton(filtro.getNombre());
        radio.putClientProperty("filtro", filtro);

        grupoFiltros.add(radio); // asegura exclusividad
        getPanelFiltros().add(radio);

        getPanelFiltros().revalidate();
        getPanelFiltros().repaint();
    }

    public Filtro getFiltroSeleccionado() {
        for (Enumeration<AbstractButton> botones = grupoFiltros.getElements(); botones.hasMoreElements();) {
            AbstractButton boton = botones.nextElement();
            if (boton.isSelected()) {
                return (Filtro) boton.getClientProperty("filtro");
            }
        }
        return null;
    }


    public void ejecutarFiltro() {
    Filtro filtroSeleccionado = getFiltroSeleccionado();
    if (filtroSeleccionado == null) {
        mainFrame.getjTextArea_salida_mensajes().setText("Debe seleccionar un filtro.");
        return;
    }

    try {
        Object resultado = filtroSeleccionado.aplicarFiltro(archivo);

        if (resultado instanceof File file && file.exists()) {
            this.archivo = file;
            mainFrame.getjTextArea_salida_mensajes().setText(
                    "Filtro aplicado: " + filtroSeleccionado.getNombre() +
                    "\nArchivo procesado: " + file.getName()
            );
        } else if (resultado instanceof List) {
            mostrarListaEnPanel((List<?>) resultado);
            mainFrame.getjTextArea_salida_mensajes().setText(
                    "Filtro aplicado: " + filtroSeleccionado.getNombre() +
                    "\nSe listaron " + ((List<?>) resultado).size() + " elementos"
            );
        } else {
            mainFrame.getjTextArea_salida_mensajes().setText(
                    "Filtro aplicado: " + filtroSeleccionado.getNombre() +
                    "\n(no generó salida compatible)"
            );
        }
    } catch (Exception e) {
        e.printStackTrace();
        mainFrame.getjTextArea_salida_mensajes().setText("Error al aplicar filtro: " + e.getMessage());
    }
}


    private void mostrarArchivoEnPanel(File archivo) {
        // Obtener el panel donde se va a mostrar el nombre del archivo
        getPanelArchivoActual().removeAll();

        // 2. Crear un JLabel con el nombre del archivo
        JLabel lbl = new JLabel(archivo.getName());
        
        getPanelArchivoActual().setLayout(new FlowLayout());

        // 3. Agregar el JLabel al panel
        getPanelArchivoActual().add(lbl);

        // 4. Actualizar la interfaz para que los cambios sean visibles
        getPanelArchivoActual().revalidate();
        getPanelArchivoActual().repaint();
    }

    private void mostrarListaEnPanel(List<?> lista) {
    // Crear la lista Swing a partir de lo que devuelva el filtro
    JList<Object> jList = new JList<>(lista.toArray());
    jList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

    // --- INICIO DE LA MODIFICACIÓN ---
    // Guardamos la referencia a esta JList en nuestro nuevo campo.
    this.listaMostrada = jList;
    // --- FIN DE LA MODIFICACIÓN ---

    // Detectar selección en la lista (sin cambios)
    jList.addListSelectionListener(e -> {
        if (!e.getValueIsAdjusting()) {
            Object seleccionado = jList.getSelectedValue();
            Filtro filtroSeleccionado = getFiltroSeleccionado();

            if (filtroSeleccionado != null && seleccionado != null) {
                File fileResuelto = filtroSeleccionado.resolverElemento(seleccionado);
                if (fileResuelto != null && fileResuelto.exists()) {
                    this.archivo = fileResuelto;
                    mostrarArchivoEnPanel(fileResuelto);
                    mainFrame.getjTextArea_salida_mensajes().setText(
                            "Archivo cargado desde lista: " + fileResuelto.getName()
                    );
                } else {
                    mainFrame.getjTextArea_salida_mensajes().setText(
                            "El elemento seleccionado no pudo resolverse como archivo."
                    );
                }
            }
        }
    });

    // Reutilizamos el JScrollPane existente, solo cambiamos su viewport
    getScrollArchivos().setViewportView(jList);
    
}

}
