package saludvital.vista.recepcion;

import saludvital.dao.AtencionDAO;
import saludvital.dao.CatalogoDAO;
import saludvital.modelo.CitaResumen;
import saludvital.modelo.Opcion;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class CitasPanel extends JPanel {
    private final JTextField txtNumAtencion = new JTextField(6);
    private final JTextField txtFecha = new JTextField(LocalDate.now().toString(), 10);
    private final JTextField txtHora = new JTextField("09:00", 6);
    private final JTextField txtIdPaciente = new JTextField(12);
    private final JTextField txtIdMedico = new JTextField(12);
    private final JComboBox<Opcion> cmbTipoConsulta = new JComboBox<>();

    private final DefaultTableModel modeloTabla;
    private final JTable tabla;

    private final AtencionDAO atencionDAO = new AtencionDAO();
    private final CatalogoDAO catalogoDAO = new CatalogoDAO();

    public CitasPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Formulario superior para agendar cita
        JPanel form = new JPanel(new GridLayout(2, 6, 8, 8));
        form.setBorder(BorderFactory.createTitledBorder("Agendar Nueva Cita"));

        form.add(new JLabel("N° Atención:"));
        form.add(txtNumAtencion);
        form.add(new JLabel("Fecha (AAAA-MM-DD):"));
        form.add(txtFecha);
        form.add(new JLabel("Hora (HH:MM):"));
        form.add(txtHora);

        form.add(new JLabel("ID Paciente:"));
        form.add(txtIdPaciente);
        form.add(new JLabel("ID Médico:"));
        form.add(txtIdMedico);
        form.add(new JLabel("Tipo Consulta:"));
        form.add(cmbTipoConsulta);

        JButton btnAgendar = new JButton("Agendar Cita");
        JButton btnRefrescar = new JButton("Cargar Citas de la Fecha");
        JPanel accionesForm = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        accionesForm.add(btnRefrescar);
        accionesForm.add(btnAgendar);

        JPanel panelNorte = new JPanel(new BorderLayout());
        panelNorte.add(form, BorderLayout.CENTER);
        panelNorte.add(accionesForm, BorderLayout.SOUTH);
        add(panelNorte, BorderLayout.NORTH);

        // Tabla de citas
        String[] cols = {"N° Atención", "Fecha", "Hora", "ID Paciente", "Paciente", "ID Médico", "Médico", "Tipo", "Estado"};
        modeloTabla = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tabla = new JTable(modeloTabla);
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        // Botones inferiores
        JButton btnLlegada = new JButton("Registrar Llegada (En curso)");
        JButton btnCancelar = new JButton("Cancelar Cita");
        JPanel panelSur = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        panelSur.add(btnLlegada);
        panelSur.add(btnCancelar);
        add(panelSur, BorderLayout.SOUTH);

        cargarTiposConsulta();
        btnAgendar.addActionListener(e -> agendar());
        btnRefrescar.addActionListener(e -> cargarCitas());
        btnLlegada.addActionListener(e -> registrarLlegada());
        btnCancelar.addActionListener(e -> cancelar());
    }

    private void cargarTiposConsulta() {
        try {
            for (Opcion op : catalogoDAO.listarTiposConsulta()) {
                cmbTipoConsulta.addItem(op);
            }
        } catch (Exception ex) {
            mostrarError("Error cargando tipos de consulta: " + ex.getMessage());
        }
    }

    private void agendar() {
        try {
            int numAtencion = Integer.parseInt(txtNumAtencion.getText().trim());
            LocalDate fecha = LocalDate.parse(txtFecha.getText().trim());
            LocalTime hora = LocalTime.parse(txtHora.getText().trim());
            String idPaciente = txtIdPaciente.getText().trim();
            String idMedico = txtIdMedico.getText().trim();
            Opcion tipo = (Opcion) cmbTipoConsulta.getSelectedItem();

            if (tipo == null) return;
            // Ajusta .getCodigo() si tu Opcion usa otro nombre
            int codTipo = Integer.parseInt(tipo.codigo());

            atencionDAO.agendarCita(numAtencion, fecha, hora, idPaciente, idMedico, codTipo);
            JOptionPane.showMessageDialog(this, "Cita agendada correctamente.");
            cargarCitas();
        } catch (Exception ex) {
            mostrarError("Error agendando cita: " + ex.getMessage());
        }
    }

    private void cargarCitas() {
        modeloTabla.setRowCount(0);
        try {
            LocalDate fecha = LocalDate.parse(txtFecha.getText().trim());
            List<CitaResumen> citas = atencionDAO.listarCitasPorFecha(fecha);
            for (CitaResumen c : citas) {
                modeloTabla.addRow(new Object[]{
                    c.getNumAtencion(), c.getFecha(), c.getHora(),
                    c.getIdPaciente(), c.getNombrePaciente(),
                    c.getIdMedico(), c.getNombreMedico(),
                    c.getTipoConsulta(), c.getEstado()
                });
            }
        } catch (Exception ex) {
            mostrarError("Error cargando citas: " + ex.getMessage());
        }
    }

    private void registrarLlegada() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            mostrarError("Selecciona una cita de la tabla.");
            return;
        }
        int numAtencion = (int) modeloTabla.getValueAt(fila, 0);
        try {
            atencionDAO.registrarLlegada(numAtencion);
            JOptionPane.showMessageDialog(this, "Llegada registrada. Estado actualizado a 'en curso'.");
            cargarCitas();
        } catch (Exception ex) {
            mostrarError("Error registrando llegada: " + ex.getMessage());
        }
    }

    private void cancelar() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            mostrarError("Selecciona una cita de la tabla.");
            return;
        }
        int numAtencion = (int) modeloTabla.getValueAt(fila, 0);
        String motivo = JOptionPane.showInputDialog(this, "Motivo de cancelación:");
        if (motivo == null || motivo.isBlank()) return;

        try {
            atencionDAO.cancelarCita(numAtencion, motivo.trim());
            JOptionPane.showMessageDialog(this, "Cita cancelada correctamente.");
            cargarCitas();
        } catch (Exception ex) {
            mostrarError("Error cancelando cita: " + ex.getMessage());
        }
    }

    private void mostrarError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}