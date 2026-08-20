-- =====================================================================================
-- FlowBoard - esquema inicial (PostgreSQL)
--
-- Reproduce el esquema que Hibernate espera del modelo de entidades, de modo que la
-- aplicacion pueda arrancar con `ddl-auto: validate`: si migraciones y entidades
-- divergieran, el arranque falla en lugar de corromper datos en silencio.
--
-- Los identificadores son cadenas UUID generadas en el dominio (UUID.randomUUID()),
-- por eso son varchar y no el tipo nativo uuid: cambiarlo obligaria a modificar todas
-- las entidades y sus mappers.
--
-- Se anaden tres cosas que el esquema anterior no tenia, porque SQLite no las emitia:
-- claves ajenas reales, indices sobre las columnas de clave ajena (PostgreSQL no los
-- crea automaticamente) y la unicidad del correo de usuario, que el codigo ya presupone.
-- =====================================================================================

-- Usuarios -----------------------------------------------------------------------------
CREATE TABLE users (
    user_id       varchar(255) NOT NULL,
    email         varchar(255),
    name          varchar(255),
    password_hash varchar(255),
    validated     boolean      NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (user_id),
    -- findByEmail/existsByEmail asumen un unico usuario por correo.
    CONSTRAINT uq_users_email UNIQUE (email)
);

-- Tableros -----------------------------------------------------------------------------
CREATE TABLE board (
    id       varchar(255) NOT NULL,
    name     varchar(255),
    owner_id varchar(255),
    state    varchar(255),
    CONSTRAINT pk_board PRIMARY KEY (id),
    CONSTRAINT ck_board_state CHECK (state IN ('ACTIVE', 'LOCKED'))
);
-- owner_id queda sin clave ajena a proposito: es una cadena suelta en el modelo,
-- sin relacion JPA hacia users.

-- Pertenencia de un usuario a un tablero ------------------------------------------------
CREATE TABLE user_board (
    id       varchar(255) NOT NULL,
    role     varchar(255),
    board_id varchar(255) NOT NULL,
    user_id  varchar(255) NOT NULL,
    CONSTRAINT pk_user_board PRIMARY KEY (id),
    CONSTRAINT ck_user_board_role CHECK (role IN ('OWNER', 'WRITER', 'READER')),
    CONSTRAINT fk_user_board_board FOREIGN KEY (board_id) REFERENCES board (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_board_user  FOREIGN KEY (user_id)  REFERENCES users (user_id)
);

CREATE INDEX idx_user_board_board ON user_board (board_id);
CREATE INDEX idx_user_board_user  ON user_board (user_id);

-- Listas -------------------------------------------------------------------------------
-- El nombre de la tabla es el derivado por defecto de CardListEntity: no lleva @Table.
CREATE TABLE card_list_entity (
    id          varchar(255) NOT NULL,
    max_size    bigint,
    title       varchar(255),
    undroppable boolean      NOT NULL,
    board_id    varchar(255) NOT NULL,
    list_order  integer,
    CONSTRAINT pk_card_list_entity PRIMARY KEY (id),
    CONSTRAINT fk_card_list_board FOREIGN KEY (board_id) REFERENCES board (id) ON DELETE CASCADE
);

CREATE INDEX idx_card_list_board ON card_list_entity (board_id);

-- Etiquetas ----------------------------------------------------------------------------
CREATE TABLE tag (
    id        varchar(255) NOT NULL,
    color_hex varchar(255),
    name      varchar(255),
    board_id  varchar(255) NOT NULL,
    CONSTRAINT pk_tag PRIMARY KEY (id),
    CONSTRAINT fk_tag_board FOREIGN KEY (board_id) REFERENCES board (id) ON DELETE CASCADE
);

CREATE INDEX idx_tag_board ON tag (board_id);

-- Tarjetas -----------------------------------------------------------------------------
-- Herencia SINGLE_TABLE: tarea y checklist comparten tabla, discriminadas por card_type.
CREATE TABLE card (
    card_type    varchar(31)  NOT NULL,
    id           varchar(255) NOT NULL,
    completed    boolean      NOT NULL,
    description  varchar(255),
    name         varchar(255),
    card_list_id varchar(255) NOT NULL,
    CONSTRAINT pk_card PRIMARY KEY (id),
    CONSTRAINT ck_card_type CHECK (card_type IN ('CHECKLIST', 'TASK')),
    CONSTRAINT fk_card_card_list FOREIGN KEY (card_list_id) REFERENCES card_list_entity (id) ON DELETE CASCADE
);

CREATE INDEX idx_card_card_list ON card (card_list_id);

-- Etiquetas asignadas a una tarjeta (@ElementCollection) --------------------------------
-- El esquema anterior no tenia ni clave primaria ni indice: toda consulta era un barrido.
CREATE TABLE card_tag (
    card_id varchar(255) NOT NULL,
    tag_id  varchar(255) NOT NULL,
    CONSTRAINT pk_card_tag PRIMARY KEY (card_id, tag_id),
    CONSTRAINT fk_card_tag_card FOREIGN KEY (card_id) REFERENCES card (id) ON DELETE CASCADE
);

-- findTaggedCardsProjection filtra por tag_id.
CREATE INDEX idx_card_tag_tag ON card_tag (tag_id);

-- Subtareas (solo en tarjetas de tipo TASK) ---------------------------------------------
CREATE TABLE sub_task (
    id          varchar(255) NOT NULL,
    completed   boolean      NOT NULL,
    description varchar(255),
    name        varchar(255),
    card_id     varchar(255) NOT NULL,
    CONSTRAINT pk_sub_task PRIMARY KEY (id),
    CONSTRAINT fk_sub_task_card FOREIGN KEY (card_id) REFERENCES card (id) ON DELETE CASCADE
);

CREATE INDEX idx_sub_task_card ON sub_task (card_id);

-- Elementos de checklist (solo en tarjetas de tipo CHECKLIST) ---------------------------
CREATE TABLE check_item (
    id      varchar(255) NOT NULL,
    checked boolean      NOT NULL,
    name    varchar(255),
    card_id varchar(255) NOT NULL,
    CONSTRAINT pk_check_item PRIMARY KEY (id),
    CONSTRAINT fk_check_item_card FOREIGN KEY (card_id) REFERENCES card (id) ON DELETE CASCADE
);

CREATE INDEX idx_check_item_card ON check_item (card_id);

-- Historial global ----------------------------------------------------------------------
-- Sin claves ajenas a proposito: es un registro de auditoria que debe sobrevivir al
-- borrado de un tablero (BoardDeletedEvent referencia tableros que ya no existen).
CREATE TABLE global_history_entry (
    entry_id    varchar(255) NOT NULL,
    board_id    varchar(255),
    description varchar(255),
    event_type  varchar(255),
    executed_by varchar(255),
    occurred_at timestamp(6),
    CONSTRAINT pk_global_history_entry PRIMARY KEY (entry_id)
);

CREATE INDEX idx_history_board_date  ON global_history_entry (board_id, occurred_at DESC);
CREATE INDEX idx_history_executed_by ON global_history_entry (executed_by);

-- Codigos de acceso para la validacion por correo ---------------------------------------
-- Unico identificador generado por la base de datos en todo el modelo.
CREATE TABLE access_codes (
    id          bigint GENERATED BY DEFAULT AS IDENTITY,
    code        varchar(255),
    email       varchar(255),
    expiry_date timestamp(6),
    CONSTRAINT pk_access_codes PRIMARY KEY (id)
);

CREATE INDEX idx_access_codes_email ON access_codes (email);
