package saludvital.vista.recepcion;

import saludvital.dao.FacturacionDAO;
import saludvital.dao.FacturacionDAO.CargoFila;
import saludvital.dao.FacturacionDAO.MedioPagoItem;
import saludvital.dao.FacturacionDAO.ResumenAtencion;
import saludvital.dao.FacturacionDAO.ServicioItem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class FacturacionPanel extends JPanel {

    private final FacturacionDAO dao = new FacturacionDAO();

    private final JTextField txtNumAtencion = new JTextField(10);
    private final JLabel lblResumen = new JLabel("Ingrese un número de atención y presione Consultar.");

    private final JComboBox<ServicioItem> cbServicios = new JComboBox<>();
    private final JSpinner spCantidad = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));
    private final JButton btnAgregarCargo = new JButton("Agregar cargo");

    private final DefaultTableModel modeloCargos = new DefaultTableModel(
            new Object[]{"ID Cargo", "Fecha/Hora", "Servicio", "Cantidad", "Costo Unit.", "Subtotal", "Factura"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tablaCargos = new JTable(modeloCargos);

    private final JButton btnGenerarFactura = new JButton("Generar factura");
    private final JComboBox<MedioPagoItem> cbMediosPago = new JComboBox<>();
    private final JTextField txtValorPago = new JTextField(10);
    private final JButton btnRegistrarPago = new JButton("Registrar pago");

    private Integer atencionActual = null;

    public FacturacionPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Panel superior: búsqueda y resumen
        JPanel norte = new JPanel(new BorderLayout(5, 5));
        JPanel buscar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnConsultar = new JButton("Consultar");
        buscar.add(new JLabel("N° Atención:"));
        buscar.add(txtNumAtencion);
        buscar.add(btnConsultar);
        norte.add(buscar, BorderLayout.NORTH);
        norte.add(lblResumen, BorderLayout.CENTER);
        add(norte, BorderLayout.NORTH);

        // Panel central: cargos adicionales
        JPanel centro = new JPanel(new BorderLayout(5, 5));
        JPanel formCargo = new JPanel(new FlowLayout(FlowLayout.LEFT));
        formCargo.add(new JLabel("Servicio:"));
        formCargo.add(cbServicios);
        formCargo.add(new JLabel("Cant.:"));
        formCargo.add(spCantidad);
        formCargo.add(btnAgregarCargo);
        centro.add(formCargo, BorderLayout.NORTH);
        centro.add(new JScrollPane(tablaCargos), BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);

        // Panel inferior: facturación y pagos
        JPanel sur = new JPanel(new FlowLayout(FlowLayout.LEFT));
        sur.add(btnGenerarFactura);
        sur.add(new JSeparator(SwingConstants.VERTICAL));
        sur.add(new JLabel("Medio:"));
        sur.add(cbMediosPago);
        sur.add(new JLabel("Valor:"));
        sur.add(txtValorPago);
        sur.add(btnRegistrarPago);
        add(sur, BorderLayout.SOUTH);

        btnConsultar.addActionListener(e -> consultar());
        btnAgregarCargo.addActionListener(e -> agregarCargo());
        btnGenerarFactura.addActionListener(e -> generarFactura());
        btnRegistrarPago.addActionListener(e -> registrarPago());

        cargarCombos();
    }

    private void cargarCombos() {
        try {
            cbServicios.removeAllItems();
            for (ServicioItem s : dao.listarServicios()) {
                cbServicios.addItem(s);
            }
            cbMediosPago.removeAllItems();
            for (MedioPagoItem m : dao.listarMediosPago()) {
                cbMediosPago.addItem(m);
            }
        } catch (SQLException ex) {
            mostrarError("No se pudieron cargar servicios o medios de pago: " + ex.getMessage());
        }
    }

    private void consultar() {
        try {
            int numAtencion = Integer.parseInt(txtNumAtencion.getText().trim());
            ResumenAtencion r = dao.obtenerResumenAtencion(numAtencion);
            if (r == null) {
                mostrarError("No existe la atención #" + numAtencion);
                return;
            }
            atencionActual = numAtencion;
            String facTxt = r.numFactura() == null
                    ? "Sin facturar"
                    : "#" + r.numFactura() + " (" + r.estadoFactura() + ")";

            lblResumen.setText(String.format(
                    "<html><b>Paciente:</b> %s | <b>Consulta:</b> %s ($%s) | <b>Servicios:</b> $%s | "
                            + "<b>Desc.:</b> %s%% | <b>Total:</b> $%s<br>"
                            + "<b>Factura:</b> %s | <b>Pagado:</b> $%s | <b>Saldo pendiente:</b> $%s</html>",
                    r.paciente(), r.tipoConsulta(), r.costoBase(), r.totalServicios(),
                    r.porcentajeDescuento(), r.totalNeto(), facTxt, r.totalPagado(), r.saldoPendiente()));

            btnGenerarFactura.setEnabled(r.numFactura() == null);
            btnRegistrarPago.setEnabled(r.numFactura() != null && r.saldoPendiente().compareTo(BigDecimal.ZERO) > 0);
            btnAgregarCargo.setEnabled(r.numFactura() == null);
            if (r.saldoPendiente().compareTo(BigDecimal.ZERO) > 0) {
                txtValorPago.setText(r.saldoPendiente().toPlainString());
            } else {
                txtValorPago.setText("");
            }

            cargarTablaCargos(numAtencion);
        } catch (NumberFormatException ex) {
            mostrarError("Ingrese un número de atención válido.");
        } catch (SQLException ex) {
            mostrarError("Error al consultar la atención: " + ex.getMessage());
        }
    }

    private void cargarTablaCargos(int numAtencion) throws SQLException {
        modeloCargos.setRowCount(0);
        List<CargoFila> cargos = dao.listarCargosPorAtencion(numAtencion);
        for (CargoFila c : cargos) {
            modeloCargos.addRow(new Object[]{
                    c.idCargo(), c.fechaHora(), c.servicio(), c.cantidad(),
                    c.costoUnitario(), c.subtotal(), c.numFactura() == null ? "Pendiente" : c.numFactura()
            });
        }
    }

    private void agregarCargo() {
        if (atencionActual == null) {
            mostrarError("Primero consulte una atención.");
            return;
        }
        ServicioItem s = (ServicioItem) cbServicios.getSelectedItem();
        if (s == null) {
            mostrarError("No hay servicios adicionales disponibles.");
            return;
        }
        try {
            int cant = (Integer) spCantidad.getValue();
            dao.agregarCargo(atencionActual, s.codServicio(), cant);
            consultar();
        } catch (Exception ex) {
            mostrarError("No se pudo agregar el cargo: " + ex.getMessage());
        }
    }

    private void generarFactura() {
        if (atencionActual == null) {
            mostrarError("Primero consulte una atención.");
            return;
        }
        try {
            int numFactura = dao.generarFactura(atencionActual);
            JOptionPane.showMessageDialog(this, "Factura #" + numFactura + " generada correctamente.");
            consultar();
        } catch (Exception ex) {
            mostrarError("No se pudo generar la factura: " + ex.getMessage());
        }
    }

    private void registrarPago() {
        if (atencionActual == null) {
            mostrarError("Primero consulte una atención.");
            return;
        }
        MedioPagoItem m = (MedioPagoItem) cbMediosPago.getSelectedItem();
        if (m == null) {
            mostrarError("No hay medios de pago disponibles.");
            return;
        }
        try {
            BigDecimal valor = new BigDecimal(txtValorPago.getText().trim().replace(",", "."));
            int numPago = dao.registrarPago(atencionActual, m.codMedio(), valor);
            JOptionPane.showMessageDialog(this, "Pago #" + numPago + " registrado correctamente.");
            consultar();
        } catch (NumberFormatException ex) {
            mostrarError("Ingrese un valor numérico válido para el pago.");
        } catch (Exception ex) {
            mostrarError("No se pudo registrar el pago: " + ex.getMessage());
        }
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Facturación", JOptionPane.ERROR_MESSAGE);
    }
}