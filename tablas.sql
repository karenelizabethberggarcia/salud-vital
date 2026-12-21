CREATE TABLE PERSONA(
    n_identificacion VARCHAR(20) PRIMARY KEY ,
    t_documento VARCHAR(5) NOT NULL UNIQUE,
    nombres VARCHAR(80) NOT NULL,
    apellidos VARCHAR(80) NOT NULL,
    f_nacimiento DATE NOT NULL,
    correo VARCHAR(100),
    calle VARCHAR(100),
    ciudad VARCHAR(60),
    CONSTRAINT chk_persona_t_documento
    CHECK ( t_documento IN ('CC', 'TI', 'CE', 'PA', 'RC')),
    CONSTRAINT chk_persona_f_nacimiento
        CHECK (f_nacimiento <= CURRENT_DATE)
);

CREATE TABLE telefono_persona (
    n_identificacion VARCHAR(20),
    telefono VARCHAR(20),
    CONSTRAINT pk_telefono_persona
        PRIMARY KEY (n_identificacion, telefono),
    CONSTRAINT fk_telefono_persona_persona
        FOREIGN KEY (n_identificacion) REFERENCES persona(n_identificacion)
);

CREATE TABLE paciente (
    n_identificacion VARCHAR(20) PRIMARY KEY,
    f_registro DATE NOT NULL,
    cod_categoria INTEGER NOT NULL,
    cod_aseguradora INTEGER,
    nit VARCHAR(20),
    n_id_acudiente VARCHAR(20),
    CONSTRAINT fk_paciente_persona
        FOREIGN KEY (n_identificacion) REFERENCES persona(n_identificacion),
    CONSTRAINT fk_paciente_c_paciente
        FOREIGN KEY (cod_categoria) REFERENCES c_paciente(cod_categoria),
    CONSTRAINT fk_paciente_aseguradora
        FOREIGN KEY (cod_aseguradora) REFERENCES aseguradora(cod_aseguradora),
    CONSTRAINT fk_paciente_emp_convenio
        FOREIGN KEY (nit) REFERENCES emp_convenio(nit),
    CONSTRAINT fk_paciente_acudiente
        FOREIGN KEY (n_id_acudiente) REFERENCES paciente(n_id_acudiente),
    CONSTRAINT chk_paciente_acudiente_distinto
        CHECK (n_id_acudiente IS NULL OR n_id_acudiente <> n_identificacion)
);

CREATE TABLE medico (
    n_identificacion VARCHAR(20) PRIMARY KEY,
    r_medico VARCHAR(20) NOT NULL,
    estado VARCHAR(10) NOT NULL,
    cod_especialidad INTEGER NOT NULL,
    n_id_supervisor VARCHAR(20),
    CONSTRAINT uq_medico_r_medico
        UNIQUE (r_medico),
    CONSTRAINT fk_medico_persona
        FOREIGN KEY (n_identificacion) REFERENCES persona(n_identificacion),
    CONSTRAINT fk_medico_especialidad
        FOREIGN KEY (cod_especialidad) REFERENCES especialidad(cod_especialidad),
    CONSTRAINT fk_medico_supervisor
        FOREIGN KEY (n_id_supervisor) REFERENCES medico(n_id_supervisor),
    CONSTRAINT chk_medico_estado
        CHECK (estado IN ('activo', 'inactivo')),
    CONSTRAINT chk_medico_supervisor_distinto
        CHECK (n_id_supervisor IS NULL OR n_id_supervisor <> n_identificacion)
);

CREATE TABLE h_medico (
    n_identificacion VARCHAR(20),
    dia_semana SMALLINT,
    h_inicio TIME NOT NULL,
    h_fin TIME NOT NULL,
    CONSTRAINT pk_h_medico
        PRIMARY KEY (n_identificacion, dia_semana, h_inicio),
    CONSTRAINT fk_h_medico_medico
        FOREIGN KEY (n_identificacion) REFERENCES medico(n_identificacion),
    CONSTRAINT chk_h_medico_dia_semana
        CHECK (dia_semana BETWEEN 1 AND 7),
    CONSTRAINT chk_h_medico_rango_horas
        CHECK (h_fin > h_inicio)
);

CREATE TABLE especialidad (
    cod_especialidad INTEGER PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE
);

CREATE TABLE c_paciente (
    cod_categoria INTEGER PRIMARY KEY,
    nombre VARCHAR(40) NOT NULL UNIQUE
);

CREATE TABLE aseguradora (
    cod_aseguradora INTEGER PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE
);

CREATE TABLE tipo_consulta (
    cod_tipo INTEGER PRIMARY KEY,
    nombre VARCHAR(40) NOT NULL UNIQUE,
    costo_base NUMERIC(12,2) NOT NULL,
    CONSTRAINT chk_tipo_consulta_costo_base
        CHECK (costo_base >= 0)
);

CREATE TABLE tipo_servicio (
    cod_tipo_servicio INTEGER PRIMARY KEY,
    nombre VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE medio_pago (
    cod_medio INTEGER PRIMARY KEY,
    nombre VARCHAR(40) NOT NULL UNIQUE
);

CREATE TABLE rol (
    cod_rol INTEGER PRIMARY KEY,
    nombre VARCHAR(40) NOT NULL UNIQUE
);

CREATE TABLE emp_convenio (
    nit VARCHAR(20) PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    estado VARCHAR(10) NOT NULL,
    CONSTRAINT chk_emp_convenio_estado
        CHECK (estado IN ('activo', 'inactivo'))
);

CREATE TABLE descuento (
    cod_descuento INTEGER PRIMARY KEY,
    nit VARCHAR(20) NOT NULL,
    porcentaje NUMERIC(5,2) NOT NULL,
    f_inicio DATE NOT NULL,
    f_fin DATE NOT NULL,
    CONSTRAINT fk_descuento_emp_convenio
        FOREIGN KEY (nit) REFERENCES emp_convenio(nit),
    CONSTRAINT chk_descuento_porcentaje
        CHECK (porcentaje > 0 AND porcentaje <= 100),
    CONSTRAINT chk_descuento_fechas
        CHECK (f_fin >= f_inicio)
);

CREATE TABLE atencion (
    num_atencion INTEGER PRIMARY KEY,
    fecha DATE NOT NULL,
    estado VARCHAR(15) NOT NULL,
    n_id_paciente VARCHAR(20) NOT NULL,
    n_id_medico VARCHAR(20) NOT NULL,
    cod_tipo INTEGER NOT NULL,
    CONSTRAINT fk_atencion_paciente
        FOREIGN KEY (n_id_paciente) REFERENCES paciente(n_id_paciente),
    CONSTRAINT fk_atencion_medico
        FOREIGN KEY (n_id_medico) REFERENCES medico(n_id_medico),
    CONSTRAINT fk_atencion_tipo_consulta
        FOREIGN KEY (cod_tipo) REFERENCES tipo_consulta(cod_tipo),
    CONSTRAINT chk_atencion_estado
        CHECK (estado IN ('programada', 'en curso', 'atendida', 'cancelada'))
);

CREATE TABLE cita (
    num_atencion INTEGER PRIMARY KEY,
    h_programada TIME NOT NULL,
    f_cancelacion DATE,
    mot_cancelacion VARCHAR(200),
    CONSTRAINT fk_cita_atencion
        FOREIGN KEY (num_atencion) REFERENCES atencion(num_atencion),
    CONSTRAINT chk_cita_cancelacion_pareja
        CHECK (
            (f_cancelacion IS NULL AND mot_cancelacion IS NULL)
            OR (f_cancelacion IS NOT NULL AND mot_cancelacion IS NOT NULL)
        )
);

CREATE TABLE turno_sin_cita (
    num_atencion INTEGER PRIMARY KEY,
    n_turno INTEGER NOT NULL,
    h_llegada TIME NOT NULL,
    CONSTRAINT fk_turno_sin_cita_atencion
        FOREIGN KEY (num_atencion) REFERENCES atencion(num_atencion),
    CONSTRAINT chk_turno_sin_cita_n_turno
        CHECK (n_turno > 0)
);

CREATE TABLE srv_adicional (
    cod_servicio INTEGER PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    costo_unitario NUMERIC(12,2) NOT NULL,
    cod_tipo_servicio INTEGER NOT NULL,
    CONSTRAINT fk_srv_adicional_tipo_servicio
        FOREIGN KEY (cod_tipo_servicio) REFERENCES tipo_servicio(cod_tipo_servicio),
    CONSTRAINT chk_srv_adicional_costo_unitario
        CHECK (costo_unitario >= 0)
);

CREATE TABLE factura (
    num_factura INTEGER PRIMARY KEY,
    f_emision DATE NOT NULL,
    estado VARCHAR(10) NOT NULL,
    num_atencion INTEGER NOT NULL UNIQUE,
    CONSTRAINT fk_factura_atencion
        FOREIGN KEY (num_atencion) REFERENCES atencion(num_atencion),
    CONSTRAINT chk_factura_estado
        CHECK (estado IN ('pendiente', 'pagada'))
);

CREATE TABLE cargo (
    id_cargo INTEGER PRIMARY KEY,
    f_hora TIMESTAMP NOT NULL,
    cantidad INTEGER NOT NULL,
    num_atencion INTEGER NOT NULL,
    cod_servicio INTEGER NOT NULL,
    num_factura INTEGER,
    CONSTRAINT fk_cargo_atencion
        FOREIGN KEY (num_atencion) REFERENCES atencion(num_atencion),
    CONSTRAINT fk_cargo_srv_adicional
        FOREIGN KEY (cod_servicio) REFERENCES srv_adicional(cod_servicio),
    CONSTRAINT fk_cargo_factura
        FOREIGN KEY (num_factura) REFERENCES factura(num_factura),
    CONSTRAINT chk_cargo_cantidad
        CHECK (cantidad > 0)
);

CREATE TABLE pago (
    num_factura INTEGER,
    num_pago INTEGER,
    f_hora TIMESTAMP NOT NULL,
    valor NUMERIC(12,2) NOT NULL,
    cod_medio INTEGER NOT NULL,
    CONSTRAINT pk_pago
        PRIMARY KEY (num_factura, num_pago),
    CONSTRAINT fk_pago_factura
        FOREIGN KEY (num_factura) REFERENCES factura(num_factura),
    CONSTRAINT fk_pago_medio_pago
        FOREIGN KEY (cod_medio) REFERENCES medio_pago(cod_medio),
    CONSTRAINT chk_pago_valor
        CHECK (valor > 0)
);

CREATE TABLE deuda (
    id_deuda INTEGER PRIMARY KEY,
    saldo_pendiente NUMERIC(12,2) NOT NULL,
    estado VARCHAR(10) NOT NULL,
    num_factura INTEGER NOT NULL UNIQUE,
    CONSTRAINT fk_deuda_factura
        FOREIGN KEY (num_factura) REFERENCES factura(num_factura),
    CONSTRAINT chk_deuda_saldo_pendiente
        CHECK (saldo_pendiente >= 0),
    CONSTRAINT chk_deuda_estado
        CHECK (estado IN ('vigente', 'saldada'))
);

CREATE TABLE usuario (
    login VARCHAR(30) PRIMARY KEY,
    contrasena VARCHAR(255) NOT NULL,
    estado VARCHAR(10) NOT NULL,
    cod_rol INTEGER NOT NULL,
    CONSTRAINT fk_usuario_rol
        FOREIGN KEY (cod_rol) REFERENCES rol(cod_rol),
    CONSTRAINT chk_usuario_estado
        CHECK (estado IN ('activo', 'inactivo'))
);