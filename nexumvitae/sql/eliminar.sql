
USE nexumvitae;


--  VIEWS

DROP VIEW IF EXISTS vw_imc_atual;      -- [F3]
DROP VIEW IF EXISTS vw_imc_utente;
DROP VIEW IF EXISTS vw_ficha_utente;
DROP VIEW IF EXISTS vw_agenda_utente;


-- PROCEDIMENTOS

DROP PROCEDURE IF EXISTS sp_validar_horarios_clinicas;


-- TRIGGERS

DROP TRIGGER IF EXISTS trg_pe_principal_insert;
DROP TRIGGER IF EXISTS trg_pe_principal_update;
DROP TRIGGER IF EXISTS trg_pe_primeira_principal;
DROP TRIGGER IF EXISTS trg_pe_manter_principal;
DROP TRIGGER IF EXISTS trg_pe_eliminar_principal;
DROP TRIGGER IF EXISTS trg_pe_chaves_imutaveis;

DROP TRIGGER IF EXISTS trg_turno_horario;
DROP TRIGGER IF EXISTS trg_turno_horario_update;
DROP TRIGGER IF EXISTS trg_turno_sem_sobreposicao_insert;
DROP TRIGGER IF EXISTS trg_turno_sem_sobreposicao_update;

DROP TRIGGER IF EXISTS trg_ato_duplicado;
DROP TRIGGER IF EXISTS trg_ato_regras_insert;
DROP TRIGGER IF EXISTS trg_ato_regras_update;

DROP TRIGGER IF EXISTS trg_participante_regras_insert;
DROP TRIGGER IF EXISTS trg_participante_regras_update;
DROP TRIGGER IF EXISTS trg_antecedente_ria21_insert;
DROP TRIGGER IF EXISTS trg_antecedente_ria21_update;

DROP TRIGGER IF EXISTS trg_diagnostico_ato_realizado_insert;
DROP TRIGGER IF EXISTS trg_diagnostico_ato_realizado_update;
DROP TRIGGER IF EXISTS trg_prescricao_ato_realizado_insert;
DROP TRIGGER IF EXISTS trg_prescricao_ato_realizado_update;
DROP TRIGGER IF EXISTS trg_requisicao_exame_regras_insert;
DROP TRIGGER IF EXISTS trg_requisicao_exame_regras_update;
DROP TRIGGER IF EXISTS trg_administracao_regras_insert;
DROP TRIGGER IF EXISTS trg_administracao_regras_update;
DROP TRIGGER IF EXISTS trg_avaliacao_insert;
DROP TRIGGER IF EXISTS trg_avaliacao_update;
DROP TRIGGER IF EXISTS trg_horario_contem_turnos;  -- [F3]
DROP TRIGGER IF EXISTS trg_utente_falecimento;     -- [F3]


-- TABELAS
-- Eliminar primeiro as tabelas dependentes e depois as referenciadas.


-- [F3] Suporte à aplicação Web
DROP TABLE IF EXISTS Utilizador;
DROP TABLE IF EXISTS ExpetativaVida;
DROP TABLE IF EXISTS Feriado;

-- Vacinação
DROP TABLE IF EXISTS Utente_PlanoVacinacao;
DROP TABLE IF EXISTS ItemPlano;
DROP TABLE IF EXISTS Administracao;
DROP TABLE IF EXISTS PlanoVacinacao;
DROP TABLE IF EXISTS Vacina;

-- Exames
DROP TABLE IF EXISTS RequisicaoExame;
DROP TABLE IF EXISTS TipoExame;

-- Atos médicos
DROP TABLE IF EXISTS Avaliacao;
DROP TABLE IF EXISTS Prescricao;
DROP TABLE IF EXISTS Medicamento;
DROP TABLE IF EXISTS AtoMedico_Diagnostico;
DROP TABLE IF EXISTS Diagnostico;
DROP TABLE IF EXISTS AtoMedico_Profissional;
DROP TABLE IF EXISTS AtoMedico;

-- Utentes
DROP TABLE IF EXISTS Antecedente;
DROP TABLE IF EXISTS Utente_PreferenciaCultural;
DROP TABLE IF EXISTS Utente;

-- Profissionais
DROP TABLE IF EXISTS Turno;
DROP TABLE IF EXISTS Afetacao;
DROP TABLE IF EXISTS Profissional_Especialidade;
DROP TABLE IF EXISTS Especialidade;
DROP TABLE IF EXISTS Profissional;

-- Clínicas
DROP TABLE IF EXISTS HorarioClinica_CategoriaCuidado;
DROP TABLE IF EXISTS HorarioClinica;
DROP TABLE IF EXISTS CategoriaCuidado;
DROP TABLE IF EXISTS Clinica;



DROP DATABASE IF EXISTS nexumvitae;

