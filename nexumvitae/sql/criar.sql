
-- NexumVitae  Sistema de Informação de Gestão de Clínicas
--
-- Revisão da 3.ª parte (aplicação Web). Alterações assinaladas com [F3]:
--   * Utente: fotografia, perfil genético (BLOB) e data de falecimento
--   * Profissional: fotografia passa a BLOB (antes era caminho de ficheiro)
--   * Novas tabelas: Feriado, ExpetativaVida, Utilizador
--   * Novas regras: RIA23 (feriados), RIA24 (utente falecido),
--     RIA25 (horário da clínica contém os turnos), cancelamento automático
--     dos agendamentos de um utente falecido
--   * Índices para pesquisa por nome e por data; vista vw_imc_atual

DROP DATABASE IF EXISTS nexumvitae;
CREATE DATABASE nexumvitae
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE nexumvitae;


SET FOREIGN_KEY_CHECKS = 1;



-- BLOCO 1: CLÍNICAS

-- Tabela principal das clínicas; PK = localidade (identifica univocamente)
CREATE TABLE Clinica (
  localidade   VARCHAR(50)   NOT NULL,
  morada       VARCHAR(150)  NOT NULL,
  latitude     DECIMAL(8,6)  NOT NULL COMMENT 'Graus, intervalo [-90, 90]',
  longitude    DECIMAL(9,6)  NOT NULL COMMENT 'Graus, intervalo [-180, 180]',
  CONSTRAINT pk_clinica    PRIMARY KEY (localidade),
  CONSTRAINT ck_latitude   CHECK (latitude  BETWEEN -90  AND  90),
  CONSTRAINT ck_longitude  CHECK (longitude BETWEEN -180 AND 180)
);

-- Horário de funcionamento por dia útil de cada clínica
-- Entidade fraca de Clinica: a PK inclui localidade
CREATE TABLE HorarioClinica (
  localidade     VARCHAR(50)  NOT NULL,
  dia_semana     VARCHAR(7)   NOT NULL
    COMMENT 'segunda | terça | quarta | quinta | sexta',
  hora_abertura  TIME         NOT NULL,
  hora_fecho     TIME         NOT NULL,
  CONSTRAINT pk_horario       PRIMARY KEY (localidade, dia_semana),
  CONSTRAINT fk_horario_clin  FOREIGN KEY (localidade) REFERENCES Clinica(localidade)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT ck_dia_semana    CHECK (dia_semana IN ('segunda','terça','quarta','quinta','sexta')),
  -- RIA 2: hora de fecho posterior à abertura
  CONSTRAINT ck_horario_horas CHECK (hora_fecho > hora_abertura)
);

-- Categorias de cuidados de saúde.
CREATE TABLE CategoriaCuidado (
  codigo  VARCHAR(5)   NOT NULL COMMENT 'Ex: CONS, ECD, CIR, MED, ENF, REA, PSI',
  nome    VARCHAR(60)  NOT NULL,
  CONSTRAINT pk_categoria PRIMARY KEY (codigo)
);

-- Associação entre HorarioClinica e CategoriaCuidado
-- (cada dia de cada clínica discrimina quais os cuidados disponíveis)
CREATE TABLE HorarioClinica_CategoriaCuidado (
  localidade   VARCHAR(50)  NOT NULL,
  dia_semana   VARCHAR(7)   NOT NULL,
  codigo       VARCHAR(5)   NOT NULL,
  CONSTRAINT pk_hcc      PRIMARY KEY (localidade, dia_semana, codigo),
  CONSTRAINT fk_hcc_hor  FOREIGN KEY (localidade, dia_semana)
    REFERENCES HorarioClinica(localidade, dia_semana)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_hcc_cat  FOREIGN KEY (codigo) REFERENCES CategoriaCuidado(codigo)
    ON UPDATE CASCADE
);



-- BLOCO 2: PROFISSIONAIS DE SAÚDE


-- Tabela de profissionais; 
CREATE TABLE Profissional (
  id_profissional  INT           NOT NULL AUTO_INCREMENT,
  nome_completo    VARCHAR(120)  NOT NULL,
  nome_clinico     VARCHAR(40)   NOT NULL COMMENT 'Nome abreviado para horários e receitas',
  nif              INT           NOT NULL COMMENT 'NIF com 9 dígitos; único',
  num_documento    VARCHAR(20)   NOT NULL COMMENT 'Cartão de Cidadão ou Passaporte; único',
  data_nascimento  DATE          NOT NULL,
  genero           VARCHAR(10)   NOT NULL,
  fotografia       MEDIUMBLOB        NULL COMMENT '[F3] Imagem (até 16 MB)',
  fotografia_tipo  VARCHAR(50)       NULL COMMENT '[F3] Tipo MIME, ex.: image/jpeg',
  email            VARCHAR(100)  NOT NULL,
  telefone         VARCHAR(15)       NULL,
  morada           VARCHAR(150)      NULL,
  categoria        VARCHAR(50)   NOT NULL,
  num_carteira     VARCHAR(20)   NOT NULL COMMENT 'Cédula profissional; único',
  estado           VARCHAR(8)    NOT NULL DEFAULT 'Ativo',
  CONSTRAINT pk_profissional      PRIMARY KEY (id_profissional),
  CONSTRAINT uq_prof_nif          UNIQUE (nif),
  CONSTRAINT uq_prof_documento    UNIQUE (num_documento),
  CONSTRAINT uq_prof_carteira     UNIQUE (num_carteira),
  CONSTRAINT ck_prof_nif_9dig     CHECK (nif BETWEEN 100000000 AND 999999999),
  CONSTRAINT ck_prof_genero       CHECK (genero   IN ('masculino','feminino','outro')),
  CONSTRAINT ck_prof_categoria    CHECK (categoria IN (
    'Médico','Enfermeiro',
    'Técnico Superior de Diagnóstico e Terapêutica',
    'Fisioterapeuta','Psicólogo','Auxiliar de Ação Médica'
  )),
  CONSTRAINT ck_prof_estado       CHECK (estado   IN ('Ativo','Inativo','Licença'))
);

-- Especialidades (cardiologia, pediatria, fisioterapia respiratória, etc)
CREATE TABLE Especialidade (
  id_especialidade  INT           NOT NULL AUTO_INCREMENT,
  nome              VARCHAR(60)   NOT NULL,
  CONSTRAINT pk_especialidade PRIMARY KEY (id_especialidade)
);

-- Associação Profissional <-> Especialidade
-- RIA 3: um profissional com especialidades tem exatamente uma marcada como principal
CREATE TABLE Profissional_Especialidade (
  id_profissional   INT      NOT NULL,
  id_especialidade  INT      NOT NULL,
  principal         TINYINT(1) NOT NULL DEFAULT 0 COMMENT '1 = especialidade principal',
  CONSTRAINT ck_pe_principal CHECK (principal IN (0,1)),
  CONSTRAINT pk_pe       PRIMARY KEY (id_profissional, id_especialidade),
  CONSTRAINT fk_pe_prof  FOREIGN KEY (id_profissional)  REFERENCES Profissional(id_profissional)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_pe_esp   FOREIGN KEY (id_especialidade) REFERENCES Especialidade(id_especialidade)
    ON UPDATE CASCADE
);

-- Trigger para garantir a RIA 3: só uma especialidade principal por profissional
DELIMITER $$
CREATE TRIGGER trg_pe_principal_insert
BEFORE INSERT ON Profissional_Especialidade
FOR EACH ROW
BEGIN
  IF NEW.principal = 1 THEN
    IF EXISTS (
      SELECT 1 FROM Profissional_Especialidade
      WHERE id_profissional = NEW.id_profissional AND principal = 1
    ) THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA3: o profissional já tem uma especialidade principal definida.';
    END IF;
  END IF;
END$$

CREATE TRIGGER trg_pe_principal_update
BEFORE UPDATE ON Profissional_Especialidade
FOR EACH ROW
BEGIN
  IF NEW.principal = 1 AND OLD.principal = 0 THEN
    IF EXISTS (
      SELECT 1 FROM Profissional_Especialidade
      WHERE id_profissional = NEW.id_profissional AND principal = 1
        AND id_especialidade <> NEW.id_especialidade
    ) THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA3: o profissional já tem uma especialidade principal definida.';
    END IF;
  END IF;
END$$
DELIMITER ;

-- Afetação: associação Profissional <-> Clinica (entidade associativa)
CREATE TABLE Afetacao (
  id_profissional  INT          NOT NULL,
  localidade       VARCHAR(50)  NOT NULL,
  tipo_vinculo     VARCHAR(25)  NOT NULL,
  CONSTRAINT pk_afetacao      PRIMARY KEY (id_profissional, localidade),
  CONSTRAINT fk_afet_prof     FOREIGN KEY (id_profissional) REFERENCES Profissional(id_profissional)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_afet_clin     FOREIGN KEY (localidade) REFERENCES Clinica(localidade)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT ck_tipo_vinculo  CHECK (tipo_vinculo IN (
    'contrato de trabalho','prestação de serviços','avença'
  ))
);

-- Turno: entidade fraca de Afetacao (profissional numa clínica)
-- RIA 4 e 5 (horas e contenção no horário).
CREATE TABLE Turno (
  id_profissional  INT          NOT NULL,
  localidade       VARCHAR(50)  NOT NULL,
  dia_semana       VARCHAR(7)   NOT NULL,
  hora_inicio      TIME         NOT NULL,
  hora_fim         TIME         NOT NULL,
  CONSTRAINT pk_turno      PRIMARY KEY (id_profissional, localidade, dia_semana, hora_inicio),
  CONSTRAINT fk_turno_afet FOREIGN KEY (id_profissional, localidade)
    REFERENCES Afetacao(id_profissional, localidade)
    ON UPDATE CASCADE ON DELETE CASCADE,
  -- RIA 4: hora_fim > hora_inicio
  CONSTRAINT ck_turno_horas CHECK (hora_fim > hora_inicio),
  CONSTRAINT ck_turno_dia CHECK (dia_semana IN ('segunda','terça','quarta','quinta','sexta'))
);

-- Trigger RIA 5: o turno tem de estar contido no horário da clínica nesse dia
DELIMITER $$
CREATE TRIGGER trg_turno_horario
BEFORE INSERT ON Turno
FOR EACH ROW
BEGIN
  DECLARE v_abertura TIME;
  DECLARE v_fecho    TIME;
  IF NOT EXISTS (
    SELECT 1 FROM HorarioClinica
     WHERE localidade = NEW.localidade AND dia_semana = NEW.dia_semana
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA5: a clínica não tem horário definido para esse dia.';
  END IF;
  SELECT hora_abertura, hora_fecho
    INTO v_abertura, v_fecho
    FROM HorarioClinica
   WHERE localidade = NEW.localidade AND dia_semana = NEW.dia_semana;
  IF NEW.hora_inicio < v_abertura OR NEW.hora_fim > v_fecho THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA5: o turno está fora do horário de funcionamento da clínica.';
  END IF;
END$$
DELIMITER ;



-- BLOCO 3: UTENTES


CREATE TABLE Utente (
  num_sns             INT           NOT NULL COMMENT 'Número SNS com 9 dígitos',
  nome                VARCHAR(120)  NOT NULL,
  data_nascimento     DATE          NOT NULL,
  -- idade é derivada; não armazenada
  genero              VARCHAR(10)   NOT NULL,
  grupo_sanguineo     VARCHAR(2)        NULL,
  fator_rh            VARCHAR(1)        NULL,
  nif                 INT           NOT NULL,
  telefone            VARCHAR(15)       NULL,
  email               VARCHAR(100)      NULL,
  -- morada composta.
  rua                 VARCHAR(100)      NULL,
  codigo_postal       VARCHAR(10)       NULL,
  distrito            VARCHAR(30)       NULL COMMENT 'Só para moradas em Portugal',
  concelho            VARCHAR(40)       NULL COMMENT 'Só para moradas em Portugal',
  freguesia           VARCHAR(80)       NULL COMMENT 'Só para moradas em Portugal',
  -- contacto de emergência composta.
  contacto_nome       VARCHAR(120)      NULL,
  contacto_grau       VARCHAR(20)       NULL,
  contacto_telefone   VARCHAR(15)       NULL,
  -- [F3] Requisito 1.1: fotografia e perfil genético (ficheiros guardados na BD).
  fotografia          MEDIUMBLOB        NULL,
  fotografia_tipo     VARCHAR(50)       NULL COMMENT 'Tipo MIME, ex.: image/jpeg',
  perfil_genetico     MEDIUMBLOB        NULL COMMENT 'Relatório do perfil genético (PDF, TXT, ...)',
  perfil_genetico_tipo VARCHAR(100)     NULL COMMENT 'Tipo MIME do relatório',
  perfil_genetico_nome VARCHAR(255)     NULL COMMENT 'Nome original do ficheiro',
  -- [F3] Requisito 2.2: a idade é calculada até à data de falecimento, se existir.
  data_falecimento    DATE              NULL,
  CONSTRAINT pk_utente        PRIMARY KEY (num_sns),
  CONSTRAINT ck_utente_falecimento CHECK (data_falecimento IS NULL OR data_falecimento >= data_nascimento),
  CONSTRAINT uq_utente_nif    UNIQUE (nif),
  CONSTRAINT ck_utente_sns_9dig CHECK (num_sns BETWEEN 100000000 AND 999999999),
  CONSTRAINT ck_utente_nif_9dig CHECK (nif BETWEEN 100000000 AND 999999999),
  CONSTRAINT ck_utente_genero CHECK (genero IN ('masculino','feminino','outro')),
  CONSTRAINT ck_utente_sangue CHECK (grupo_sanguineo IN ('A','B','AB','O') OR grupo_sanguineo IS NULL),
  CONSTRAINT ck_utente_rh     CHECK (fator_rh IN ('+','-') OR fator_rh IS NULL),
  CONSTRAINT ck_utente_grau   CHECK (contacto_grau IN (
    'pai','mãe','cônjuge','filho(a)','irmão(ã)','outro'
  ) OR contacto_grau IS NULL),
  -- RIA 20: os três componentes da morada portuguesa são preenchidos em conjunto.
  CONSTRAINT ck_utente_morada_pt CHECK (
    (distrito IS NULL AND concelho IS NULL AND freguesia IS NULL) OR
    (distrito IS NOT NULL AND concelho IS NOT NULL AND freguesia IS NOT NULL)
  )
);

-- Preferências linguísticas/culturais (atributo multivalor)
CREATE TABLE Utente_PreferenciaCultural (
  num_sns     INT           NOT NULL,
  preferencia VARCHAR(100)  NOT NULL,
  CONSTRAINT pk_pref_cult     PRIMARY KEY (num_sns, preferencia),
  CONSTRAINT fk_pref_utente   FOREIGN KEY (num_sns) REFERENCES Utente(num_sns)
    ON UPDATE CASCADE ON DELETE CASCADE
);

-- Antecedentes clínicos do utente 
CREATE TABLE Antecedente (
  num_sns            INT           NOT NULL,
  num_seq            INT           NOT NULL COMMENT 'Sequência dentro do utente, > 0',
  tipo               VARCHAR(15)   NOT NULL,
  descricao          VARCHAR(255)  NOT NULL,
  data_antecedente   DATE              NULL,
  CONSTRAINT pk_antecedente     PRIMARY KEY (num_sns, num_seq),
  CONSTRAINT fk_ant_utente      FOREIGN KEY (num_sns) REFERENCES Utente(num_sns)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT ck_ant_tipo        CHECK (tipo IN (
    'alergia','doenca_cronica','cirurgico','familiar','habito'
  )),
  CONSTRAINT ck_ant_num_seq     CHECK (num_seq > 0)
);



-- BLOCO 4: ATOS MÉDICOS


CREATE TABLE AtoMedico (
  id_ato             INT            NOT NULL AUTO_INCREMENT,
  data_hora          DATETIME       NOT NULL,
  estado             VARCHAR(10)    NOT NULL DEFAULT 'agendado',
  motivo             VARCHAR(255)       NULL COMMENT 'Motivo do agendamento',
  sintomas           VARCHAR(1000)      NULL COMMENT 'Anamnese',
  notas_clinicas     VARCHAR(2000)      NULL COMMENT 'Observações e evolução médica',
  -- Sinais vitais e biometria (só preenchidos em atos realizados)
  pressao_arterial   VARCHAR(7)         NULL COMMENT 'sistolica/diastolica em mmHg',
  freq_cardiaca      INT                NULL COMMENT 'bpm',
  temperatura        DECIMAL(3,1)       NULL COMMENT 'graus Celsius',
  peso               DECIMAL(5,2)       NULL COMMENT 'kg',
  altura             DECIMAL(3,2)       NULL COMMENT 'metros',
  -- imc é derivado (peso / altura^2); 
  -- Chaves estrangeiras
  num_sns            INT            NOT NULL,
  localidade         VARCHAR(50)    NOT NULL,
  codigo_categoria   VARCHAR(5)     NOT NULL,
  id_responsavel     INT            NOT NULL,
  id_preferido       INT                NULL COMMENT 'Profissional preferido pelo utente (opcional)',
  CONSTRAINT pk_ato             PRIMARY KEY (id_ato),
  CONSTRAINT fk_ato_utente      FOREIGN KEY (num_sns)          REFERENCES Utente(num_sns)
    ON UPDATE CASCADE,
  CONSTRAINT fk_ato_clinica     FOREIGN KEY (localidade)       REFERENCES Clinica(localidade)
    ON UPDATE CASCADE,
  CONSTRAINT fk_ato_categoria   FOREIGN KEY (codigo_categoria) REFERENCES CategoriaCuidado(codigo)
    ON UPDATE CASCADE,
  CONSTRAINT fk_ato_resp        FOREIGN KEY (id_responsavel)   REFERENCES Profissional(id_profissional)
    ON UPDATE CASCADE,
  CONSTRAINT fk_ato_pref        FOREIGN KEY (id_preferido)     REFERENCES Profissional(id_profissional)
    ON UPDATE CASCADE,
  CONSTRAINT ck_ato_estado      CHECK (estado IN ('agendado','realizado','cancelado','adiado')),
  CONSTRAINT ck_ato_fc          CHECK (freq_cardiaca  IS NULL OR freq_cardiaca  > 0),
  CONSTRAINT ck_ato_peso        CHECK (peso           IS NULL OR peso           > 0),
  CONSTRAINT ck_ato_altura      CHECK (altura         IS NULL OR altura         > 0)
);

-- RIA 13 e 14 para impedir duplicação de atos ativos do mesmo utente.
DELIMITER $$
CREATE TRIGGER trg_ato_duplicado
BEFORE INSERT ON AtoMedico
FOR EACH ROW
BEGIN
  IF NEW.estado IN ('agendado','adiado') THEN
    IF EXISTS (
      SELECT 1 FROM AtoMedico
       WHERE num_sns = NEW.num_sns
         AND codigo_categoria = NEW.codigo_categoria
         AND estado IN ('agendado','adiado')
    ) THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA13: o utente já tem um ato ativo nessa categoria de cuidado.';
    END IF;
    IF EXISTS (
      SELECT 1 FROM AtoMedico
       WHERE num_sns = NEW.num_sns
         AND data_hora = NEW.data_hora
         AND estado IN ('agendado','adiado')
    ) THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA14: o utente já tem um ato ativo nesse horário.';
    END IF;
  END IF;
END$$
DELIMITER ;

-- Profissionais que participam num ato
CREATE TABLE AtoMedico_Profissional (
  id_ato           INT           NOT NULL,
  id_profissional  INT           NOT NULL,
  funcao           VARCHAR(50)   NOT NULL COMMENT 'Papel no ato (ex: enfermeiro, anestesista)',
  CONSTRAINT pk_amp      PRIMARY KEY (id_ato, id_profissional),
  CONSTRAINT fk_amp_ato  FOREIGN KEY (id_ato)           REFERENCES AtoMedico(id_ato)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_amp_prof FOREIGN KEY (id_profissional)  REFERENCES Profissional(id_profissional)
    ON UPDATE CASCADE
);

-- Diagnósticos ICD-11
CREATE TABLE Diagnostico (
  codigo_icd11  VARCHAR(20)   NOT NULL COMMENT 'Código ICD-11',
  descricao     VARCHAR(255)  NOT NULL,
  CONSTRAINT pk_diagnostico PRIMARY KEY (codigo_icd11)
);

-- Associação  AtoMedico <-> Diagnostico
CREATE TABLE AtoMedico_Diagnostico (
  id_ato        INT           NOT NULL,
  codigo_icd11  VARCHAR(20)   NOT NULL,
  CONSTRAINT pk_amd       PRIMARY KEY (id_ato, codigo_icd11),
  CONSTRAINT fk_amd_ato   FOREIGN KEY (id_ato)       REFERENCES AtoMedico(id_ato)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_amd_diag  FOREIGN KEY (codigo_icd11) REFERENCES Diagnostico(codigo_icd11)
    ON UPDATE CASCADE
);

-- Medicamentos
CREATE TABLE Medicamento (
  id_medicamento  INT           NOT NULL AUTO_INCREMENT,
  nome            VARCHAR(100)  NOT NULL,
  CONSTRAINT pk_medicamento PRIMARY KEY (id_medicamento)
);

-- Prescrições 
CREATE TABLE Prescricao (
  id_ato          INT           NOT NULL,
  num_linha       INT           NOT NULL COMMENT 'Linha dentro do ato, > 0',
  dosagem         VARCHAR(30)       NULL,
  posologia       VARCHAR(100)      NULL,
  duracao         INT               NULL COMMENT 'Dias, > 0',
  id_medicamento  INT           NOT NULL,
  CONSTRAINT pk_prescricao     PRIMARY KEY (id_ato, num_linha),
  CONSTRAINT fk_presc_ato      FOREIGN KEY (id_ato)         REFERENCES AtoMedico(id_ato)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_presc_med      FOREIGN KEY (id_medicamento) REFERENCES Medicamento(id_medicamento)
    ON UPDATE CASCADE,
  CONSTRAINT ck_presc_num_lin  CHECK (num_linha > 0),
  CONSTRAINT ck_presc_duracao  CHECK (duracao IS NULL OR duracao > 0)
);

-- Avaliação do utente ao ato.
CREATE TABLE Avaliacao (
  id_ato           INT            NOT NULL,
  data_avaliacao   DATETIME       NOT NULL,
  opiniao          VARCHAR(500)       NULL,
  classificacao    VARCHAR(20)    NOT NULL,
  CONSTRAINT pk_avaliacao      PRIMARY KEY (id_ato),
  CONSTRAINT fk_aval_ato       FOREIGN KEY (id_ato) REFERENCES AtoMedico(id_ato)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT ck_aval_classif   CHECK (classificacao IN ('adorei','gostei','não pretendo voltar'))
);

-- Trigger RIA 19: só se avalia um ato 'realizado' e data_avaliacao >= data_hora do ato
DELIMITER $$
CREATE TRIGGER trg_avaliacao_insert
BEFORE INSERT ON Avaliacao
FOR EACH ROW
BEGIN
  DECLARE v_estado    VARCHAR(10);
  DECLARE v_data_hora DATETIME;
  SELECT estado, data_hora INTO v_estado, v_data_hora
    FROM AtoMedico WHERE id_ato = NEW.id_ato;
  IF v_estado <> 'realizado' THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA19: só se pode avaliar um ato com estado "realizado".';
  END IF;
  IF NEW.data_avaliacao < v_data_hora THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA19: a data de avaliação não pode ser anterior ao ato.';
  END IF;
END$$
DELIMITER ;



-- BLOCO 5: EXAMES E VACINAÇÃO


-- Tipos de exame (imagiologia, análises clínicas, etc)
CREATE TABLE TipoExame (
  id_tipo_exame  INT           NOT NULL AUTO_INCREMENT,
  nome           VARCHAR(100)  NOT NULL,
  categoria      VARCHAR(20)   NOT NULL,
  CONSTRAINT pk_tipo_exame     PRIMARY KEY (id_tipo_exame),
  CONSTRAINT ck_exame_categ    CHECK (categoria IN ('imagiologia','funcional','análises clínicas'))
);

-- Requisições de exame (entre AtoMedico e TipoExame)
-- id_ato_realizacao: ato onde o exame foi efetivamente realizado.
CREATE TABLE RequisicaoExame (
  id_ato              INT            NOT NULL COMMENT 'Ato que requisitou o exame',
  id_tipo_exame       INT            NOT NULL,
  resultado           VARCHAR(2000)      NULL,
  ficheiro_relatorio  VARCHAR(255)       NULL COMMENT 'Caminho do ficheiro anexo',
  id_ato_realizacao   INT                NULL COMMENT 'Ato onde foi realizado (pode diferir)',
  CONSTRAINT pk_req_exame      PRIMARY KEY (id_ato, id_tipo_exame),
  CONSTRAINT fk_req_ato        FOREIGN KEY (id_ato)            REFERENCES AtoMedico(id_ato)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_req_tipo       FOREIGN KEY (id_tipo_exame)     REFERENCES TipoExame(id_tipo_exame)
    ON UPDATE CASCADE,
  CONSTRAINT fk_req_ato_real   FOREIGN KEY (id_ato_realizacao) REFERENCES AtoMedico(id_ato)
    ON UPDATE CASCADE
);

-- Vacinas
CREATE TABLE Vacina (
  id_vacina  INT           NOT NULL AUTO_INCREMENT,
  nome       VARCHAR(100)  NOT NULL,
  CONSTRAINT pk_vacina PRIMARY KEY (id_vacina)
);

-- Administração de vacinas num ato,  AtoMedico <-> Vacina
CREATE TABLE Administracao (
  id_ato     INT  NOT NULL,
  id_vacina  INT  NOT NULL,
  dose       INT  NOT NULL COMMENT 'Número da dose administrada, > 0',
  CONSTRAINT pk_admin       PRIMARY KEY (id_ato, id_vacina),
  CONSTRAINT fk_adm_ato     FOREIGN KEY (id_ato)    REFERENCES AtoMedico(id_ato)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_adm_vacina  FOREIGN KEY (id_vacina) REFERENCES Vacina(id_vacina)
    ON UPDATE CASCADE,
  CONSTRAINT ck_adm_dose    CHECK (dose > 0)
);

-- Planos de vacinação
CREATE TABLE PlanoVacinacao (
  id_plano  INT           NOT NULL AUTO_INCREMENT,
  nome      VARCHAR(100)  NOT NULL,
  CONSTRAINT pk_plano PRIMARY KEY (id_plano)
);

-- Vacinas previstas num plano, PlanoVacinacao <-> Vacina
CREATE TABLE ItemPlano (
  id_plano   INT  NOT NULL,
  id_vacina  INT  NOT NULL,
  num_dose   INT  NOT NULL COMMENT 'Doses previstas no plano, > 0',
  CONSTRAINT pk_item_plano    PRIMARY KEY (id_plano, id_vacina),
  CONSTRAINT fk_item_plano_p  FOREIGN KEY (id_plano)  REFERENCES PlanoVacinacao(id_plano)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_item_plano_v  FOREIGN KEY (id_vacina) REFERENCES Vacina(id_vacina)
    ON UPDATE CASCADE,
  CONSTRAINT ck_item_num_dose CHECK (num_dose > 0)
);

-- Utentes que seguem planos de vacinação 
CREATE TABLE Utente_PlanoVacinacao (
  num_sns   INT      NOT NULL,
  id_plano  INT      NOT NULL,
  CONSTRAINT pk_upv       PRIMARY KEY (num_sns, id_plano),
  CONSTRAINT fk_upv_ute   FOREIGN KEY (num_sns)  REFERENCES Utente(num_sns)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_upv_plano FOREIGN KEY (id_plano) REFERENCES PlanoVacinacao(id_plano)
    ON UPDATE CASCADE
);



-- TRIGGERS E PROCEDIMENTOS DAS RESTRIÇÕES APLICACIONAIS


DELIMITER $$

-- RIA 3: a primeira especialidade de um profissional tem de ser principal.
CREATE TRIGGER trg_pe_primeira_principal
BEFORE INSERT ON Profissional_Especialidade
FOR EACH ROW
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM Profissional_Especialidade
     WHERE id_profissional = NEW.id_profissional
  ) AND NEW.principal <> 1 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA3: a primeira especialidade do profissional tem de ser principal.';
  END IF;
END$$

-- RIA 3: não é permitido retirar a marca de principal mantendo a associação.
CREATE TRIGGER trg_pe_manter_principal
BEFORE UPDATE ON Profissional_Especialidade
FOR EACH ROW
BEGIN
  IF OLD.principal = 1 AND NEW.principal = 0 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA3: um profissional com especialidades tem de manter uma especialidade principal.';
  END IF;
END$$

-- RIA 3: a especialidade principal só pode ser eliminada se for a única especialidade.
CREATE TRIGGER trg_pe_eliminar_principal
BEFORE DELETE ON Profissional_Especialidade
FOR EACH ROW
BEGIN
  IF OLD.principal = 1 AND EXISTS (
    SELECT 1 FROM Profissional_Especialidade
     WHERE id_profissional = OLD.id_profissional
       AND id_especialidade <> OLD.id_especialidade
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA3: não se pode eliminar a especialidade principal enquanto existirem outras.';
  END IF;
END$$

-- RIA 3: as chaves da associação alteram-se por eliminação/inserção,
-- preservando a validação da especialidade principal.
CREATE TRIGGER trg_pe_chaves_imutaveis
BEFORE UPDATE ON Profissional_Especialidade
FOR EACH ROW
BEGIN
  IF NEW.id_profissional <> OLD.id_profissional
     OR NEW.id_especialidade <> OLD.id_especialidade THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA3: para alterar a associação, elimine e volte a inserir a linha.';
  END IF;
END$$

-- RIA 5: também validar a contenção do turno quando é alterado.
CREATE TRIGGER trg_turno_horario_update
BEFORE UPDATE ON Turno
FOR EACH ROW
BEGIN
  DECLARE v_abertura TIME;
  DECLARE v_fecho TIME;
  IF NOT EXISTS (
    SELECT 1 FROM HorarioClinica
     WHERE localidade = NEW.localidade AND dia_semana = NEW.dia_semana
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA5: a clínica não tem horário definido para esse dia.';
  END IF;
  SELECT hora_abertura, hora_fecho INTO v_abertura, v_fecho
    FROM HorarioClinica
   WHERE localidade = NEW.localidade AND dia_semana = NEW.dia_semana;
  IF NEW.hora_inicio < v_abertura OR NEW.hora_fim > v_fecho THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA5: o turno está fora do horário de funcionamento da clínica.';
  END IF;
END$$

-- RIA 6: turnos do mesmo profissional não podem sobrepor-se, mesmo noutras clínicas.
CREATE TRIGGER trg_turno_sem_sobreposicao_insert
BEFORE INSERT ON Turno
FOR EACH ROW
BEGIN
  IF EXISTS (
    SELECT 1 FROM Turno t
     WHERE t.id_profissional = NEW.id_profissional
       AND t.dia_semana = NEW.dia_semana
       AND NEW.hora_inicio < t.hora_fim
       AND NEW.hora_fim > t.hora_inicio
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA6: os turnos do profissional não podem sobrepor-se no mesmo dia.';
  END IF;
END$$

CREATE TRIGGER trg_turno_sem_sobreposicao_update
BEFORE UPDATE ON Turno
FOR EACH ROW
BEGIN
  IF EXISTS (
    SELECT 1 FROM Turno t
     WHERE t.id_profissional = NEW.id_profissional
       AND t.dia_semana = NEW.dia_semana
       AND NOT (t.localidade  = NEW.localidade
                AND t.hora_inicio = NEW.hora_inicio)
       AND NEW.hora_inicio < t.hora_fim
       AND NEW.hora_fim > t.hora_inicio
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA6: os turnos do profissional não podem sobrepor-se no mesmo dia.';
  END IF;
END$$

-- RIA 7, 9, 10, 11, 12 e 16: validar responsáveis, agenda, horário,
-- categoria profissional, data futura e estado realizado no INSERT.
CREATE TRIGGER trg_ato_regras_insert
BEFORE INSERT ON AtoMedico
FOR EACH ROW
BEGIN
  DECLARE v_dia VARCHAR(7);
  DECLARE v_categoria_prof VARCHAR(50);
  DECLARE v_estado_prof VARCHAR(8);

  SET v_dia = CASE DAYOFWEEK(NEW.data_hora)
    WHEN 2 THEN 'segunda'
    WHEN 3 THEN 'terça'
    WHEN 4 THEN 'quarta'
    WHEN 5 THEN 'quinta'
    WHEN 6 THEN 'sexta'
    ELSE NULL
  END;

  -- RIA 7: responsável e profissional preferido têm afetação na clínica.
  IF NOT EXISTS (
    SELECT 1 FROM Afetacao
     WHERE id_profissional = NEW.id_responsavel
       AND localidade = NEW.localidade
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA7: o responsável não está afeto à clínica do ato.';
  END IF;
  IF NEW.id_preferido IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM Afetacao
     WHERE id_profissional = NEW.id_preferido
       AND localidade = NEW.localidade
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA7: o profissional preferido não está afeto à clínica do ato.';
  END IF;

  SELECT categoria, estado INTO v_categoria_prof, v_estado_prof
    FROM Profissional WHERE id_profissional = NEW.id_responsavel;

  -- RIA 9 e 12: atos agendados/adiados exigem responsável ativo,
  -- horário dentro de um turno e data/hora futura.
  IF NEW.estado IN ('agendado','adiado') THEN
    IF v_estado_prof <> 'Ativo' THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA9: o responsável do ato tem de estar Ativo.';
    END IF;
    IF NEW.data_hora <= CURRENT_TIMESTAMP THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA12: um ato agendado/adiado tem de ter data/hora futura.';
    END IF;
    IF v_dia IS NULL OR NOT EXISTS (
      SELECT 1 FROM Turno t
       WHERE t.id_profissional = NEW.id_responsavel
         AND t.localidade = NEW.localidade
         AND t.dia_semana = v_dia
         AND TIME(NEW.data_hora) >= t.hora_inicio
         AND TIME(NEW.data_hora) < t.hora_fim
    ) THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA9: a data/hora do ato não está contida num turno do responsável.';
    END IF;
  END IF;

  -- [F3] RIA 23: as clínicas não funcionam em feriados.
  IF NEW.estado IN ('agendado','adiado')
     AND EXISTS (SELECT 1 FROM Feriado WHERE data = DATE(NEW.data_hora)) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA23: as clínicas não funcionam em feriados.';
  END IF;

  -- [F3] RIA 24: não há atos depois da data de falecimento do utente.
  IF EXISTS (
    SELECT 1 FROM Utente
     WHERE num_sns = NEW.num_sns
       AND data_falecimento IS NOT NULL
       AND DATE(NEW.data_hora) > data_falecimento
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA24: o utente faleceu antes da data/hora do ato.';
  END IF;

  -- RIA 10: categoria oferecida e hora dentro do horário da clínica.
  IF v_dia IS NULL OR NOT EXISTS (
    SELECT 1
      FROM HorarioClinica h
      JOIN HorarioClinica_CategoriaCuidado hc
        ON hc.localidade = h.localidade AND hc.dia_semana = h.dia_semana
     WHERE h.localidade = NEW.localidade
       AND h.dia_semana = v_dia
       AND hc.codigo = NEW.codigo_categoria
       AND TIME(NEW.data_hora) >= h.hora_abertura
       AND TIME(NEW.data_hora) < h.hora_fecho
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA10: a clínica não oferece essa categoria nesse dia/horário.';
  END IF;

  -- RIA 11: correspondência entre categoria de cuidado e categoria profissional.
  IF NOT (
       (NEW.codigo_categoria IN ('CONS','CIR','MED') AND v_categoria_prof = 'Médico')
    OR (NEW.codigo_categoria = 'ECD' AND v_categoria_prof = 'Técnico Superior de Diagnóstico e Terapêutica')
    OR (NEW.codigo_categoria = 'ENF' AND v_categoria_prof = 'Enfermeiro')
    OR (NEW.codigo_categoria = 'REA' AND v_categoria_prof = 'Fisioterapeuta')
    OR (NEW.codigo_categoria = 'PSI' AND v_categoria_prof = 'Psicólogo')
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA11: a categoria profissional do responsável não é elegível para este cuidado.';
  END IF;

  -- RIA 17: os dados clínicos só podem ser registados em atos realizados.
  IF NEW.estado <> 'realizado' AND (NEW.sintomas IS NOT NULL OR NEW.notas_clinicas IS NOT NULL
     OR NEW.pressao_arterial IS NOT NULL OR NEW.freq_cardiaca IS NOT NULL
     OR NEW.temperatura IS NOT NULL OR NEW.peso IS NOT NULL OR NEW.altura IS NOT NULL) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA17: os dados clínicos só podem existir em atos realizados.';
  END IF;

  -- RIA 16: um ato só pode ser inserido como realizado se já tiver ocorrido.
  IF NEW.estado = 'realizado' AND NEW.data_hora >= CURRENT_TIMESTAMP THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA16: um ato futuro não pode ter estado realizado.';
  END IF;
END$$

-- RIA 7, 9, 10, 11, 12, 13, 14, 15 e 16: validação equivalente no UPDATE.
CREATE TRIGGER trg_ato_regras_update
BEFORE UPDATE ON AtoMedico
FOR EACH ROW
BEGIN
  DECLARE v_dia VARCHAR(7);
  DECLARE v_categoria_prof VARCHAR(50);
  DECLARE v_estado_prof VARCHAR(8);

  SET v_dia = CASE DAYOFWEEK(NEW.data_hora)
    WHEN 2 THEN 'segunda'
    WHEN 3 THEN 'terça'
    WHEN 4 THEN 'quarta'
    WHEN 5 THEN 'quinta'
    WHEN 6 THEN 'sexta'
    ELSE NULL
  END;

  -- RIA 15: realizado e cancelado são estados finais; cancelar/adiar
  -- só é permitido antes da hora marcada.
  IF OLD.estado IN ('realizado','cancelado') AND NEW.estado <> OLD.estado THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA15: realizado e cancelado são estados finais.';
  END IF;
  IF OLD.estado IN ('agendado','adiado') AND NEW.estado IN ('cancelado','adiado')
     AND OLD.data_hora <= CURRENT_TIMESTAMP THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA15: só se pode cancelar/adiar um ato antes da hora marcada.';
  END IF;
  IF NEW.estado = 'adiado'
   AND (OLD.estado <> 'adiado' OR NEW.data_hora <> OLD.data_hora)
   AND (NEW.data_hora <= CURRENT_TIMESTAMP OR NEW.data_hora <= OLD.data_hora) THEN
  SIGNAL SQLSTATE '45000'
    SET MESSAGE_TEXT = 'RIA15: a nova data/hora de um ato adiado tem de ser futura e posterior à anterior.';
END IF;

  IF NOT EXISTS (
    SELECT 1 FROM Afetacao
     WHERE id_profissional = NEW.id_responsavel
       AND localidade = NEW.localidade
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA7: o responsável não está afeto à clínica do ato.';
  END IF;
  IF NEW.id_preferido IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM Afetacao
     WHERE id_profissional = NEW.id_preferido
       AND localidade = NEW.localidade
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA7: o profissional preferido não está afeto à clínica do ato.';
  END IF;

  -- RIA 7 e 8: uma alteração da clínica/responsável não pode invalidar participantes já registados.
  IF EXISTS (
    SELECT 1 FROM AtoMedico_Profissional ap
     WHERE ap.id_ato = OLD.id_ato
       AND ap.id_profissional = NEW.id_responsavel
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA8: o responsável não pode constar também como participante.';
  END IF;
  IF EXISTS (
    SELECT 1 FROM AtoMedico_Profissional ap
    WHERE ap.id_ato = OLD.id_ato
      AND NOT EXISTS (
        SELECT 1 FROM Afetacao af
         WHERE af.id_profissional = ap.id_profissional
           AND af.localidade = NEW.localidade
      )
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA7: existe um participante sem afetação à nova clínica do ato.';
  END IF;

  SELECT categoria, estado INTO v_categoria_prof, v_estado_prof
    FROM Profissional WHERE id_profissional = NEW.id_responsavel;

  IF NEW.estado IN ('agendado','adiado') THEN
    IF v_estado_prof <> 'Ativo' THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA9: o responsável do ato tem de estar Ativo.';
    END IF;
    IF NEW.data_hora <= CURRENT_TIMESTAMP THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA12: um ato agendado/adiado tem de ter data/hora futura.';
    END IF;
    IF v_dia IS NULL OR NOT EXISTS (
      SELECT 1 FROM Turno t
       WHERE t.id_profissional = NEW.id_responsavel
         AND t.localidade = NEW.localidade
         AND t.dia_semana = v_dia
         AND TIME(NEW.data_hora) >= t.hora_inicio
         AND TIME(NEW.data_hora) < t.hora_fim
    ) THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA9: a data/hora do ato não está contida num turno do responsável.';
    END IF;
    -- [F3] RIA 23 e 24 ao reagendar.
    IF EXISTS (SELECT 1 FROM Feriado WHERE data = DATE(NEW.data_hora)) THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA23: as clínicas não funcionam em feriados.';
    END IF;
    IF EXISTS (
      SELECT 1 FROM Utente
       WHERE num_sns = NEW.num_sns
         AND data_falecimento IS NOT NULL
         AND DATE(NEW.data_hora) > data_falecimento
    ) THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA24: o utente faleceu antes da data/hora do ato.';
    END IF;
  END IF;

  IF v_dia IS NULL OR NOT EXISTS (
    SELECT 1
      FROM HorarioClinica h
      JOIN HorarioClinica_CategoriaCuidado hc
        ON hc.localidade = h.localidade AND hc.dia_semana = h.dia_semana
     WHERE h.localidade = NEW.localidade
       AND h.dia_semana = v_dia
       AND hc.codigo = NEW.codigo_categoria
       AND TIME(NEW.data_hora) >= h.hora_abertura
       AND TIME(NEW.data_hora) < h.hora_fecho
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA10: a clínica não oferece essa categoria nesse dia/horário.';
  END IF;

  IF NOT (
       (NEW.codigo_categoria IN ('CONS','CIR','MED') AND v_categoria_prof = 'Médico')
    OR (NEW.codigo_categoria = 'ECD' AND v_categoria_prof = 'Técnico Superior de Diagnóstico e Terapêutica')
    OR (NEW.codigo_categoria = 'ENF' AND v_categoria_prof = 'Enfermeiro')
    OR (NEW.codigo_categoria = 'REA' AND v_categoria_prof = 'Fisioterapeuta')
    OR (NEW.codigo_categoria = 'PSI' AND v_categoria_prof = 'Psicólogo')
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA11: a categoria profissional do responsável não é elegível para este cuidado.';
  END IF;

  IF NEW.estado IN ('agendado','adiado') THEN
    IF EXISTS (
      SELECT 1 FROM AtoMedico a
       WHERE a.id_ato <> OLD.id_ato
         AND a.num_sns = NEW.num_sns
         AND a.codigo_categoria = NEW.codigo_categoria
         AND a.estado IN ('agendado','adiado')
    ) THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA13: o utente já tem um ato ativo nessa categoria de cuidado.';
    END IF;
    IF EXISTS (
      SELECT 1 FROM AtoMedico a
       WHERE a.id_ato <> OLD.id_ato
         AND a.num_sns = NEW.num_sns
         AND a.data_hora = NEW.data_hora
         AND a.estado IN ('agendado','adiado')
    ) THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA14: o utente já tem um ato ativo nesse horário.';
    END IF;
  END IF;

  -- RIA 17: os dados clínicos só podem ser registados em atos realizados.
  IF NEW.estado <> 'realizado' AND (NEW.sintomas IS NOT NULL OR NEW.notas_clinicas IS NOT NULL
     OR NEW.pressao_arterial IS NOT NULL OR NEW.freq_cardiaca IS NOT NULL
     OR NEW.temperatura IS NOT NULL OR NEW.peso IS NOT NULL OR NEW.altura IS NOT NULL) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA17: os dados clínicos só podem existir em atos realizados.';
  END IF;

  IF NEW.estado = 'realizado' AND NEW.data_hora >= CURRENT_TIMESTAMP THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA16: um ato futuro não pode ter estado realizado.';
  END IF;
END$$

-- RIA 7 e 8: participantes têm afetação à clínica e não podem ser o responsável.
CREATE TRIGGER trg_participante_regras_insert
BEFORE INSERT ON AtoMedico_Profissional
FOR EACH ROW
BEGIN
  DECLARE v_localidade VARCHAR(50);
  DECLARE v_responsavel INT;
  SELECT localidade, id_responsavel INTO v_localidade, v_responsavel
    FROM AtoMedico WHERE id_ato = NEW.id_ato;
  IF NEW.id_profissional = v_responsavel THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA8: o responsável não pode constar também como participante.';
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM Afetacao
     WHERE id_profissional = NEW.id_profissional AND localidade = v_localidade
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA7: o participante não está afeto à clínica do ato.';
  END IF;
END$$

CREATE TRIGGER trg_participante_regras_update
BEFORE UPDATE ON AtoMedico_Profissional
FOR EACH ROW
BEGIN
  DECLARE v_localidade VARCHAR(50);
  DECLARE v_responsavel INT;
  SELECT localidade, id_responsavel INTO v_localidade, v_responsavel
    FROM AtoMedico WHERE id_ato = NEW.id_ato;
  IF NEW.id_profissional = v_responsavel THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA8: o responsável não pode constar também como participante.';
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM Afetacao
     WHERE id_profissional = NEW.id_profissional AND localidade = v_localidade
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA7: o participante não está afeto à clínica do ato.';
  END IF;
END$$

-- RIA 17: diagnósticos apenas em atos realizados.
CREATE TRIGGER trg_diagnostico_ato_realizado_insert
BEFORE INSERT ON AtoMedico_Diagnostico
FOR EACH ROW
BEGIN
  IF NOT EXISTS (SELECT 1 FROM AtoMedico WHERE id_ato = NEW.id_ato AND estado = 'realizado') THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA17: só podem ser associados diagnósticos a atos realizados.';
  END IF;
END$$

CREATE TRIGGER trg_diagnostico_ato_realizado_update
BEFORE UPDATE ON AtoMedico_Diagnostico
FOR EACH ROW
BEGIN
  IF NOT EXISTS (SELECT 1 FROM AtoMedico WHERE id_ato = NEW.id_ato AND estado = 'realizado') THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA17: só podem ser associados diagnósticos a atos realizados.';
  END IF;
END$$

-- RIA 17: prescrições apenas em atos realizados.
CREATE TRIGGER trg_prescricao_ato_realizado_insert
BEFORE INSERT ON Prescricao
FOR EACH ROW
BEGIN
  IF NOT EXISTS (SELECT 1 FROM AtoMedico WHERE id_ato = NEW.id_ato AND estado = 'realizado') THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA17: só podem existir prescrições em atos realizados.';
  END IF;
END$$

CREATE TRIGGER trg_prescricao_ato_realizado_update
BEFORE UPDATE ON Prescricao
FOR EACH ROW
BEGIN
  IF NOT EXISTS (SELECT 1 FROM AtoMedico WHERE id_ato = NEW.id_ato AND estado = 'realizado') THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA17: só podem existir prescrições em atos realizados.';
  END IF;
END$$

-- RIA 21: em antecedentes não 'familiar', data_antecedente >= data_nascimento do utente.
CREATE TRIGGER trg_antecedente_ria21_insert
BEFORE INSERT ON Antecedente
FOR EACH ROW
BEGIN
  DECLARE v_data_nasc DATE;
  IF NEW.tipo <> 'familiar' AND NEW.data_antecedente IS NOT NULL THEN
    SELECT data_nascimento INTO v_data_nasc
      FROM Utente WHERE num_sns = NEW.num_sns;
    IF NEW.data_antecedente < v_data_nasc THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA21: data_antecedente nao pode ser anterior a data de nascimento do utente.';
    END IF;
  END IF;
END$$

CREATE TRIGGER trg_antecedente_ria21_update
BEFORE UPDATE ON Antecedente
FOR EACH ROW
BEGIN
  DECLARE v_data_nasc DATE;
  IF NEW.tipo <> 'familiar' AND NEW.data_antecedente IS NOT NULL THEN
    SELECT data_nascimento INTO v_data_nasc
      FROM Utente WHERE num_sns = NEW.num_sns;
    IF NEW.data_antecedente < v_data_nasc THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA21: data_antecedente nao pode ser anterior a data de nascimento do utente.';
    END IF;
  END IF;
END$$

-- RIA 17 e 18: requisição e realização de exames em atos realizados;
-- a realização tem de ser do mesmo utente e não anterior à requisição.
CREATE TRIGGER trg_requisicao_exame_regras_insert
BEFORE INSERT ON RequisicaoExame
FOR EACH ROW
BEGIN
  DECLARE v_utente_req INT;
  DECLARE v_data_req DATETIME;
  DECLARE v_utente_real INT;
  DECLARE v_data_real DATETIME;
  IF NOT EXISTS (SELECT 1 FROM AtoMedico WHERE id_ato = NEW.id_ato AND estado = 'realizado') THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA17: só podem existir requisições de exame em atos realizados.';
  END IF;
  IF NEW.id_ato_realizacao IS NOT NULL THEN
    IF NOT EXISTS (SELECT 1 FROM AtoMedico WHERE id_ato = NEW.id_ato_realizacao AND estado = 'realizado') THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA17: o exame só pode ser realizado num ato realizado.';
    END IF;
    SELECT num_sns, data_hora INTO v_utente_req, v_data_req
      FROM AtoMedico WHERE id_ato = NEW.id_ato;
    SELECT num_sns, data_hora INTO v_utente_real, v_data_real
      FROM AtoMedico WHERE id_ato = NEW.id_ato_realizacao;
    IF v_utente_req <> v_utente_real THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA18: o exame tem de ser realizado para o mesmo utente que o requisitou.';
    END IF;
    IF v_data_real < v_data_req THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA18: a realização do exame não pode ser anterior à requisição.';
    END IF;
  END IF;
END$$

CREATE TRIGGER trg_requisicao_exame_regras_update
BEFORE UPDATE ON RequisicaoExame
FOR EACH ROW
BEGIN
  DECLARE v_utente_req INT;
  DECLARE v_data_req DATETIME;
  DECLARE v_utente_real INT;
  DECLARE v_data_real DATETIME;
  IF NOT EXISTS (SELECT 1 FROM AtoMedico WHERE id_ato = NEW.id_ato AND estado = 'realizado') THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA17: só podem existir requisições de exame em atos realizados.';
  END IF;
  IF NEW.id_ato_realizacao IS NOT NULL THEN
    IF NOT EXISTS (SELECT 1 FROM AtoMedico WHERE id_ato = NEW.id_ato_realizacao AND estado = 'realizado') THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA17: o exame só pode ser realizado num ato realizado.';
    END IF;
    SELECT num_sns, data_hora INTO v_utente_req, v_data_req
      FROM AtoMedico WHERE id_ato = NEW.id_ato;
    SELECT num_sns, data_hora INTO v_utente_real, v_data_real
      FROM AtoMedico WHERE id_ato = NEW.id_ato_realizacao;
    IF v_utente_req <> v_utente_real THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA18: o exame tem de ser realizado para o mesmo utente que o requisitou.';
    END IF;
    IF v_data_real < v_data_req THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RIA18: a realização do exame não pode ser anterior à requisição.';
    END IF;
  END IF;
END$$

-- RIA 17 e 22: vacinas apenas em atos realizados; dose sem repetição
-- para o mesmo utente/vacina e com sequência temporal.
CREATE TRIGGER trg_administracao_regras_insert
BEFORE INSERT ON Administracao
FOR EACH ROW
BEGIN
  DECLARE v_utente INT;
  DECLARE v_data DATETIME;
  IF NOT EXISTS (SELECT 1 FROM AtoMedico WHERE id_ato = NEW.id_ato AND estado = 'realizado') THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA17: só podem ser administradas vacinas em atos realizados.';
  END IF;
  SELECT num_sns, data_hora INTO v_utente, v_data
    FROM AtoMedico WHERE id_ato = NEW.id_ato;
  IF EXISTS (
    SELECT 1 FROM Administracao ad
    JOIN AtoMedico a ON a.id_ato = ad.id_ato
     WHERE a.num_sns = v_utente
       AND ad.id_vacina = NEW.id_vacina
       AND ad.dose = NEW.dose
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA22: a mesma dose da vacina não pode ser administrada duas vezes ao utente.';
  END IF;
  IF NEW.dose > 1 AND NOT EXISTS (
    SELECT 1 FROM Administracao ad
    JOIN AtoMedico a ON a.id_ato = ad.id_ato
     WHERE a.num_sns = v_utente
       AND ad.id_vacina = NEW.id_vacina
       AND ad.dose = NEW.dose - 1
       AND a.data_hora < v_data
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA22: a dose anterior da vacina tem de estar administrada primeiro.';
  END IF;
END$$

CREATE TRIGGER trg_administracao_regras_update
BEFORE UPDATE ON Administracao
FOR EACH ROW
BEGIN
  DECLARE v_utente INT;
  DECLARE v_data DATETIME;
  IF NOT EXISTS (SELECT 1 FROM AtoMedico WHERE id_ato = NEW.id_ato AND estado = 'realizado') THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA17: só podem ser administradas vacinas em atos realizados.';
  END IF;
  SELECT num_sns, data_hora INTO v_utente, v_data
    FROM AtoMedico WHERE id_ato = NEW.id_ato;
  IF EXISTS (
    SELECT 1 FROM Administracao ad
    JOIN AtoMedico a ON a.id_ato = ad.id_ato
     WHERE a.num_sns = v_utente
       AND ad.id_vacina = NEW.id_vacina
       AND ad.dose = NEW.dose
       AND NOT (ad.id_ato = OLD.id_ato AND ad.id_vacina = OLD.id_vacina)
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA22: a mesma dose da vacina não pode ser administrada duas vezes ao utente.';
  END IF;
  IF NEW.dose > 1 AND NOT EXISTS (
    SELECT 1 FROM Administracao ad
    JOIN AtoMedico a ON a.id_ato = ad.id_ato
     WHERE a.num_sns = v_utente
       AND ad.id_vacina = NEW.id_vacina
       AND ad.dose = NEW.dose - 1
       AND a.data_hora < v_data
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA22: a dose anterior da vacina tem de estar administrada primeiro.';
  END IF;
END$$

-- RIA 19: também validar alterações a uma avaliação existente.
CREATE TRIGGER trg_avaliacao_update
BEFORE UPDATE ON Avaliacao
FOR EACH ROW
BEGIN
  DECLARE v_estado VARCHAR(10);
  DECLARE v_data_hora DATETIME;
  SELECT estado, data_hora INTO v_estado, v_data_hora
    FROM AtoMedico WHERE id_ato = NEW.id_ato;
  IF v_estado <> 'realizado' THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA19: só se pode avaliar um ato com estado realizado.';
  END IF;
  IF NEW.data_avaliacao < v_data_hora THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA19: a data de avaliação não pode ser anterior ao ato.';
  END IF;
END$$

DELIMITER ;

-- BLOCO 6 [F3]: SUPORTE À APLICAÇÃO WEB


-- Feriados nacionais: as clínicas nunca funcionam em feriados (requisito 4.2, RIA 23).
CREATE TABLE Feriado (
  data       DATE          NOT NULL,
  descricao  VARCHAR(100)  NOT NULL,
  CONSTRAINT pk_feriado PRIMARY KEY (data)
);

-- Esperança de vida à nascença por género (requisito 4.6). Fonte: INE.
CREATE TABLE ExpetativaVida (
  genero  VARCHAR(10)   NOT NULL,
  anos    DECIMAL(4,1)  NOT NULL,
  CONSTRAINT pk_expetativa       PRIMARY KEY (genero),
  CONSTRAINT ck_expetativa_gen   CHECK (genero IN ('masculino','feminino','outro')),
  CONSTRAINT ck_expetativa_anos  CHECK (anos > 0)
);

-- Utilizadores da aplicação e respetivo perfil.
-- A password é guardada como SHA-256(salt || password), nunca em claro.
-- Um utilizador 'utente' está ligado a um Utente; um 'profissional' a um Profissional.
-- As FK não têm ações referenciais porque o MySQL não permite usar essas colunas no CHECK.
CREATE TABLE Utilizador (
  username         VARCHAR(30)  NOT NULL,
  password_hash    CHAR(64)     NOT NULL COMMENT 'SHA-256 em hexadecimal',
  salt             CHAR(32)     NOT NULL,
  perfil           VARCHAR(13)  NOT NULL,
  num_sns          INT              NULL,
  id_profissional  INT              NULL,
  ativo            TINYINT(1)   NOT NULL DEFAULT 1,
  CONSTRAINT pk_utilizador        PRIMARY KEY (username),
  CONSTRAINT uq_utilizador_sns    UNIQUE (num_sns),
  CONSTRAINT uq_utilizador_prof   UNIQUE (id_profissional),
  CONSTRAINT fk_utilizador_utente FOREIGN KEY (num_sns) REFERENCES Utente(num_sns),
  CONSTRAINT fk_utilizador_prof   FOREIGN KEY (id_profissional) REFERENCES Profissional(id_profissional),
  CONSTRAINT ck_utilizador_perfil CHECK (perfil IN ('rececionista','profissional','utente','gerente')),
  CONSTRAINT ck_utilizador_ativo  CHECK (ativo IN (0,1)),
  CONSTRAINT ck_utilizador_ligacao CHECK (
    (perfil = 'utente'       AND num_sns IS NOT NULL AND id_profissional IS NULL) OR
    (perfil = 'profissional' AND id_profissional IS NOT NULL AND num_sns IS NULL) OR
    (perfil IN ('rececionista','gerente') AND num_sns IS NULL AND id_profissional IS NULL)
  )
);

-- Índices para o autocomplete por nome (2.1) e para as pesquisas por data (2.3, 4.8, 4.9).
CREATE INDEX ix_utente_nome    ON Utente(nome);
CREATE INDEX ix_ato_data_hora  ON AtoMedico(data_hora);

DELIMITER $$

-- RIA 25: ao alterar o horário de uma clínica (4.2), os turnos desse dia
-- têm de continuar contidos no novo horário.
CREATE TRIGGER trg_horario_contem_turnos
BEFORE UPDATE ON HorarioClinica
FOR EACH ROW
BEGIN
  IF EXISTS (
    SELECT 1 FROM Turno t
     WHERE t.localidade = OLD.localidade
       AND t.dia_semana = OLD.dia_semana
       AND (t.hora_inicio < NEW.hora_abertura OR t.hora_fim > NEW.hora_fecho)
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA25: o novo horário deixa turnos de profissionais de fora.';
  END IF;
END$$

-- Quando se regista o falecimento de um utente, os seus agendamentos futuros são cancelados.
CREATE TRIGGER trg_utente_falecimento
AFTER UPDATE ON Utente
FOR EACH ROW
BEGIN
  IF NEW.data_falecimento IS NOT NULL
     AND (OLD.data_falecimento IS NULL OR OLD.data_falecimento <> NEW.data_falecimento) THEN
    UPDATE AtoMedico
       SET estado = 'cancelado'
     WHERE num_sns = NEW.num_sns
       AND estado IN ('agendado','adiado')
       AND data_hora > CURRENT_TIMESTAMP;
  END IF;
END$$

DELIMITER ;


-- RIA 1:  é verificada no fim do carregamento porque depende de outras.
DELIMITER $$
CREATE PROCEDURE sp_validar_horarios_clinicas()
BEGIN
  IF EXISTS (
    SELECT c.localidade
      FROM Clinica c
      LEFT JOIN HorarioClinica h ON h.localidade = c.localidade
     GROUP BY c.localidade
    HAVING COUNT(DISTINCT h.dia_semana) <> 5
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'RIA1: cada clínica tem de possuir horário para os cinco dias úteis.';
  END IF;
END$$
DELIMITER ;


-- VIEWS ÚTEIS (Melhorias)


-- agenda do utente (atos agendados ou adiados)
CREATE OR REPLACE VIEW vw_agenda_utente AS
SELECT
  a.id_ato,
  u.nome            AS utente,
  a.data_hora,
  a.estado,
  c.nome            AS categoria,
  a.localidade      AS clinica,
  p.nome_clinico    AS responsavel,
  a.motivo
FROM AtoMedico a
JOIN Utente          u ON u.num_sns          = a.num_sns
JOIN CategoriaCuidado c ON c.codigo          = a.codigo_categoria
JOIN Profissional    p ON p.id_profissional  = a.id_responsavel
WHERE a.estado IN ('agendado','adiado');


-- ficha resumida do utente com idade e IMC calculados
CREATE OR REPLACE VIEW vw_ficha_utente AS
SELECT
  u.num_sns,
  u.nome,
  -- [F3] idade até à data de falecimento, se existir
  TIMESTAMPDIFF(YEAR, u.data_nascimento, COALESCE(u.data_falecimento, CURDATE())) AS idade,
  u.data_falecimento,
  u.genero,
  CONCAT(u.grupo_sanguineo, u.fator_rh)                    AS grupo_sanguineo,
  u.email,
  u.telefone,
  -- Último ato realizado
  (SELECT MAX(a.data_hora)
     FROM AtoMedico a
    WHERE a.num_sns = u.num_sns AND a.estado = 'realizado')  AS ultimo_ato
FROM Utente u;

-- IMC do último ato realizado por utente
CREATE OR REPLACE VIEW vw_imc_utente AS
SELECT
  a.num_sns,
  u.nome,
  a.data_hora,
  a.peso,
  a.altura,
  ROUND(a.peso / (a.altura * a.altura), 1)  AS imc
FROM AtoMedico a
JOIN Utente u ON u.num_sns = a.num_sns
WHERE a.estado = 'realizado'
  AND a.peso   IS NOT NULL
  AND a.altura IS NOT NULL;


-- [F3] IMC atual de cada utente: o do último ato realizado com peso e altura (requisito 4.7).
CREATE OR REPLACE VIEW vw_imc_atual AS
SELECT
  a.num_sns,
  u.nome,
  a.data_hora,
  a.peso,
  a.altura,
  ROUND(a.peso / (a.altura * a.altura), 1)  AS imc
FROM AtoMedico a
JOIN Utente u ON u.num_sns = a.num_sns
WHERE a.estado = 'realizado'
  AND a.peso   IS NOT NULL
  AND a.altura IS NOT NULL
  AND a.data_hora = (
    SELECT MAX(a2.data_hora)
      FROM AtoMedico a2
     WHERE a2.num_sns = a.num_sns
       AND a2.estado = 'realizado'
       AND a2.peso   IS NOT NULL
       AND a2.altura IS NOT NULL
  );
