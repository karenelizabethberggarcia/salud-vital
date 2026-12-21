package saludvital.vista.recepcion;

import saludvital.dao.CatalogoDAO;
import saludvital.dao.SinCitaDAO;
import saludvital.modelo.Opcion;
import saludvital.modelo.SinCita;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class SinCitaPanel extends JPanel {

    private final SinCitaDAO dao = new SinCitaDAO();
    private final CatalogoDAO catalogos = new CatalogoDAO();

    // Formulario
    private final JTextField txtNumAtencion = new JTextField(10);
    private final JTextField txtNumTurno = new JTextField(6);
    private final JTextField txtFecha = new JTextField(LocalDate.now().toString(), 10);
    private final JTextField txtHora = new JTextField(LocalTime.now().withSecond(0).withNano(0).toString(), 8);
    private final JTextField txtIdPaciente = new JTextField(14);
    private final JTextField txtIdMedico = new JTextField(14);
    private final JComboBox<Opcion> cmbTipoConsulta = new JComboBox<>();

    // Tabla de médicos disponibles (Criterio 1)
    private final DefaultTableModel modeloMedicos = new DefaultTableModel(
            new String[]{"ID Médico", "Médico", "Especialidad", "Hora Inicio", "Hora Fin"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tablaMedicos = new JTable(modeloMedicos);

    // Tabla de turnos registrados (Criterio 2)
    private final DefaultTableModel modeloTurnos = new DefaultTableModel(
            new String[]{"N° Atención", "N° Turno", "Fecha", "Hora Llegada", "ID Paciente",
                    "Paciente", "ID Médico", "Médico", "Tipo Consulta", "Estado"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tablaTurnos = new JTable(modeloTurnos);

    public SinCitaPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        add(construirFormulario(), BorderLayout.NORTH);
        add(construirTablas(), BorderLayout.CENTER);

        cargarTiposConsulta();
        sugerirSiguienteTurno();
        cargarMedicosDisponibles();
        cargarTurnos();
    }

    private JPanel construirFormulario() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder("Asignar Turno (Atención sin cita previa)"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;

        // Fila 0
        agregarCampo(p, c, 0, 0, "N° Atención:", txtNumAtencion);
        agregarCampo(p, c, 2, 0, "N° Turno:", txtNumTurno);
        agregarCampo(p, c, 4, 0, "Fecha (AAAA-MM-DD):", txtFecha);

        // Fila 1
        agregarCampo(p, c, 0, 1, "Hora Llegada (HH:MM):", txtHora);
        agregarCampo(p, c, 2, 1, "ID Paciente:", txtIdPaciente);
        agregarCampo(p, c, 4, 1, "ID Médico:", txtIdMedico);

        // Fila 2
        agregarCampo(p, c, 0, 2, "Tipo Consulta:", cmbTipoConsulta);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton btnMedicos = new JButton("Ver Médicos Disponibles");
        JButton btnTurnos = new JButton("Cargar Turnos");
        JButton btnRegistrar = new JButton("Registrar Turno");

        btnMedicos.addActionListener(e -> cargarMedicosDisponibles());
        btnTurnos.addActionListener(e -> cargarTurnos());
        btnRegistrar.addActionListener(e -> registrarTurno());

        botones.add(btnMedicos);
        botones.add(btnTurnos);
        botones.add(btnRegistrar);

        c.gridx = 2;
        c.gridy = 2;
        c.gridwidth = 4;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        p.add(botones, c);

        return p;
    }

    private void agregarCampo(JPanel p, GridBagConstraints c, int x, int y,
                                String etiqueta, java.awt.Component comp) {
        c.gridwidth = 1;
        c.gridx = x;
        c.gridy = y;
        c.weightx = 0.0;
        c.fill = GridBagConstraints.NONE;
        p.add(new JLabel(etiqueta), c);

        c.gridx = x + 1;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        p.add(comp, c);
    }

    private JSplitPane construirTablas() {
        JPanel panelMedicos = new JPanel(new BorderLayout());
        panelMedicos.setBorder(BorderFactory.createTitledBorder(
                "Médicos disponibles en este momento (clic para seleccionar)"));
        panelMedicos.add(new JScrollPane(tablaMedicos), BorderLayout.CENTER);

        // Al hacer clic en un médico, se llena automáticamente txtIdMedico
        tablaMedicos.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tablaMedicos.getSelectedRow() >= 0) {
                int fila = tablaMedicos.getSelectedRow();
                txtIdMedico.setText(modeloMedicos.getValueAt(fila, 0).toString());
            }
        });

        JPanel panelTurnos = new JPanel(new BorderLayout());
        panelTurnos.setBorder(BorderFactory.createTitledBorder("Turnos registrados del día"));
        panelTurnos.add(new JScrollPane(tablaTurnos), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, panelMedicos, panelTurnos);
        split.setResizeWeight(0.35);
        return split;
    }

    private void cargarTiposConsulta() {
        try {
            catalogos.listarTiposConsulta().forEach(cmbTipoConsulta::addItem);
        } catch (SQLException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, "Error cargando tipos de consulta: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void sugerirSiguienteTurno() {
        try {
            LocalDate fecha = LocalDate.parse(txtFecha.getText().trim());
            txtNumTurno.setText(String.valueOf(dao.siguienteTurno(fecha)));
        } catch (Exception ex) {
            txtNumTurno.setText("1");
        }
    }

    private void cargarMedicosDisponibles() {
        try {
            LocalDate fecha = LocalDate.parse(txtFecha.getText().trim());
            LocalTime hora = LocalTime.parse(txtHora.getText().trim());

            int diaSemana = fecha.getDayOfWeek().getValue();

            List<String[]> medicos = dao.listarMedicosDisponibles(diaSemana, hora);
            modeloMedicos.setRowCount(0);
            for (String[] m : medicos) {
                modeloMedicos.addRow(m);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error consultando médicos disponibles: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void registrarTurno() {
        try {
            int numAtencion = Integer.parseInt(txtNumAtencion.getText().trim());
            int numTurno = Integer.parseInt(txtNumTurno.getText().trim());
            LocalDate fecha = LocalDate.parse(txtFecha.getText().trim());
            LocalTime hora = LocalTime.parse(txtHora.getText().trim());
            String idPaciente = txtIdPaciente.getText().trim();
            String idMedico = txtIdMedico.getText().trim();
            Opcion tipo = (Opcion) cmbTipoConsulta.getSelectedItem();

            if (idPaciente.isBlank() || idMedico.isBlank()) {
                throw new IllegalArgumentException("Debes indicar el ID del paciente y del médico.");
            }
            if (tipo == null || tipo.codigo() == null) {
                throw new IllegalArgumentException("Selecciona un tipo de consulta.");
            }

            dao.registrar(numAtencion, numTurno, fecha, hora, idPaciente, idMedico,
                    Integer.parseInt(tipo.codigo()));

            JOptionPane.showMessageDialog(this, "Turno registrado correctamente.",
                    "Listo", JOptionPane.INFORMATION_MESSAGE);
            sugerirSiguienteTurno();
            cargarTurnos();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error registrando turno: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarTurnos() {
        try {
            LocalDate fecha = LocalDate.parse(txtFecha.getText().trim());
            List<SinCita> lista = dao.listarPorFecha(fecha);
            modeloTurnos.setRowCount(0);
            for (SinCita sc : lista) {
                modeloTurnos.addRow(new Object[]{
                        sc.numAtencion(),
                        sc.numTurno(),
                        sc.fecha(),
                        sc.horaLlegada(),
                        sc.idPaciente(),
                        sc.nombrePaciente(),
                        sc.idMedico(),
                        sc.nombreMedico(),
                        sc.tipoConsulta(),
                        sc.estado()
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error cargando turnos: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}