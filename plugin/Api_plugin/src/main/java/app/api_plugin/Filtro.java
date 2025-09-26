/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package app.api_plugin;

/**
 *
 * @author jimmy
 */
import java.io.File;

public interface Filtro {
    Object aplicarFiltro(File archivo);
    String getNombre();
    String getTipo();
    default File resolverElemento(Object o) { return null; }
}