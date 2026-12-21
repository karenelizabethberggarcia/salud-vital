package saludvital.vista.recepcion;

import saludvital.dao.CatalogoDAO;
import saludvital.dao.MedicoDAO;
import saludvital.modelo.MedicoDisponible;
import saludvital.modelo.Opcion;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class MedicosDisponiblesPanel extends JPanel {
    private final JComboBox<Opcion> cmbEspecialidad = new JComboBox<>();
    private final JButton btnBuscar = new JButton("Buscar");
    private final DefaultTableModel modeloTabla;
    private final MedicoDAO medicoDAO = new MedicoDAO();
    private final CatalogoDAO catalogoDAO = new CatalogoDAO();

    public MedicosDisponiblesPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Barra de filtro superior
        JPanel panelFiltro = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelFiltro.add(new JLabel("Especialidad:"));
        panelFiltro.add(cmbEspecialidad);
        panelFiltro.add(btnBuscar);
        add(panelFiltro, BorderLayout.NORTH);

        // Tabla de resultados
        String[] columnas = {"ID Médico", "Nombre", "Registro", "Especialidad", "Día (1-7)", "Hora Inicio", "Hora Fin"};
        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tabla = new JTable(modeloTabla);
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        cargarEspecialidades();
        btnBuscar.addActionListener(e -> buscarMedicos());
    }

    private void cargarEspecialidades() {
        try {
            // Ajusta el nombre del método según cómo lo tengas en tu CatalogoDAO
            for (Opcion op : catalogoDAO.listarEspecialidades()) {
                cmbEspecialidad.addItem(op);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error cargando especialidades: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void buscarMedicos() {
        Opcion seleccion = (Opcion) cmbEspecialidad.getSelectedItem();
        if (seleccion == null) return;

        modeloTabla.setRowCount(0);
        try {
            // Si tu Opcion es un record o usa getCodigo(), cámbialo por el que corresponda:
            int codEspecialidad = Integer.parseInt(seleccion.codigo());
            List<MedicoDisponible> medicos = medicoDAO.listarPorEspecialidad(codEspecialidad);
            if (medicos.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No hay médicos disponibles para esta especialidad.",
                        "Información", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            for (MedicoDisponible m : medicos) {
                modeloTabla.addRow(new Object[]{
                    m.getnIdentificacion(),
                    m.getNombreCompleto(),
                    m.getrMedico(),
                    m.getEspecialidad(),
                    m.getDiaSemana(),
                    m.gethInicio(),
                    m.gethFin()
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error consultando médicos: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}