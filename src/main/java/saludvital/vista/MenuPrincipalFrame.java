package saludvital.vista;

import saludvital.modelo.Sesion;
import saludvital.modelo.UsuarioAutenticado;
import saludvital.vista.administracion.AdminCatalogosPanel;
import saludvital.vista.administracion.AdminConveniosPanel;
import saludvital.vista.administracion.AdminCostosPanel;
import saludvital.vista.administracion.AdminServiciosPanel;
import saludvital.vista.direccion.ReportesPanel;
import saludvital.vista.recepcion.CitasPanel;
import saludvital.vista.recepcion.CostosDescuentosPanel;
import saludvital.vista.recepcion.FacturacionPanel;
import saludvital.vista.recepcion.MedicosDisponiblesPanel;
import saludvital.vista.recepcion.PacientesPanel;
import saludvital.vista.recepcion.SinCitaPanel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;

/**
 * Ventana principal. Cada perfil ve solo sus pestañas.
 * A medida que construyas pantallas, reemplaza los paneles de ejemplo.
 */
public class MenuPrincipalFrame extends JFrame {

    public MenuPrincipalFrame(UsuarioAutenticado usuario) {
        super("Salud Vital - " + usuario.perfil());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setPreferredSize(new Dimension(950, 620));

        JTabbedPane pestanas = new JTabbedPane();
        switch (usuario.perfil()) {
            case RECEPCIONISTA -> {
                pestanas.addTab("Pacientes", new PacientesPanel());
                pestanas.addTab("Médicos disponibles", new MedicosDisponiblesPanel());
                pestanas.addTab("Citas", new CitasPanel());
                pestanas.addTab("Sin cita", new SinCitaPanel());
                pestanas.addTab("Facturación", new FacturacionPanel());
                pestanas.addTab("Costos y Descuentos", new CostosDescuentosPanel());
            }
            case ADMINISTRADOR -> {
                pestanas.addTab("Tarifas", pendiente("servicios"));
                pestanas.addTab("Costos de Consultas", new AdminCostosPanel());
                pestanas.addTab("Convenios", new AdminConveniosPanel());
                pestanas.addTab("Catálogos", new AdminCatalogosPanel());
                pestanas.addTab("Médicos", pendiente("Médicos y horarios"));
                pestanas.addTab("Usuarios", pendiente("Usuarios y roles"));
                pestanas.addTab("Costos de Consultas", new AdminCostosPanel());
                pestanas.addTab("Servicios Adicionales", new AdminServiciosPanel());
            }
            case DIRECCION -> {
                pestanas.addTab("Servicios", pendiente("Listado de servicios y especialidades"));
                pestanas.addTab("Citas de paciente", pendiente("Informe de citas de un paciente"));
                pestanas.addTab("Ingresos", pendiente("Consolidado mensual de servicios adicionales"));
                pestanas.addTab("Estadísticas", pendiente("Ocupación, más solicitados, cancelación"));
                pestanas.addTab("Deudas", pendiente("Pacientes con deudas"));
                pestanas.addTab("Reportes", new ReportesPanel());
            }
        }

        JButton btnSalir = new JButton("Cerrar sesión");
        btnSalir.addActionListener(e -> {
            Sesion.cerrar();
            new LoginFrame().setVisible(true);
            dispose();
        });
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        barra.add(new JLabel("Usuario: " + usuario.login() + "  "));
        barra.add(btnSalir);

        add(barra, BorderLayout.NORTH);
        add(pestanas, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel pendiente(String descripcion) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        p.add(new JLabel("Pendiente de construir: " + descripcion), BorderLayout.NORTH);
        return p;
    }
}