package Vistas.componentes;

import java.util.regex.Pattern;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;

/** Filtro en vivo reutilizable. Evita KeyListeners duplicados y regex inválidas. */
public final class FiltroTabla {
    private FiltroTabla() {}
    public static TableRowSorter<TableModel> instalar(JTable tabla, JTextField campo, int... columnas){
        TableRowSorter<TableModel> sorter=new TableRowSorter<>(tabla.getModel()); tabla.setRowSorter(sorter);
        Runnable filtrar=()->{
            String q=campo.getText()==null?"":campo.getText().trim();
            if(q.isEmpty()){sorter.setRowFilter(null);return;}
            sorter.setRowFilter(columnas==null||columnas.length==0 ? RowFilter.regexFilter("(?i)"+Pattern.quote(q)) : RowFilter.regexFilter("(?i)"+Pattern.quote(q),columnas));
        };
        campo.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){filtrar.run();} public void removeUpdate(DocumentEvent e){filtrar.run();} public void changedUpdate(DocumentEvent e){filtrar.run();}});
        return sorter;
    }
}
