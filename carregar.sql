


USE nexumvitae;




-- CATEGORIAS DE CUIDADOS 

INSERT INTO CategoriaCuidado (codigo, nome) VALUES
  ('CONS', 'Consultas Médicas de Especialidade'),
  ('ECD',  'Exames Complementares de Diagnóstico'),
  ('CIR',  'Intervenções Cirúrgicas e Bloco Ambulatório'),
  ('MED',  'Medicina Preventiva e Promoção da Saúde'),
  ('ENF',  'Tratamentos Terapêuticos e Atos de Enfermagem'),
  ('REA',  'Reabilitação e Fisioterapia'),
  ('PSI',  'Saúde Mental e Acompanhamento Psicológico');



-- CLÍNICAS 

-- Clínica 1 
INSERT INTO Clinica VALUES
  ('Lisboa', 'Avenida da Liberdade 150, 1250-096 Lisboa', 38.717749, -9.142685);

-- Clínica 2 
INSERT INTO Clinica VALUES
  ('Setúbal', 'Rua Bocage 45, 2900-312 Setúbal', 38.524039, -8.891543);

-- Clínica 3 
INSERT INTO Clinica VALUES
  ('Cascais', 'Rua Frederico Arouca 23, 2750-353 Cascais', 38.696701, -9.421200);



-- HORÁRIOS DAS CLÍNICAS

-- Lisboa: 08:00–20:00 de segunda a sexta
INSERT INTO HorarioClinica VALUES
  ('Lisboa', 'segunda', '08:00:00', '20:00:00'),
  ('Lisboa', 'terça',   '08:00:00', '20:00:00'),
  ('Lisboa', 'quarta',  '08:00:00', '20:00:00'),
  ('Lisboa', 'quinta',  '08:00:00', '20:00:00'),
  ('Lisboa', 'sexta',   '08:00:00', '18:00:00');

-- Setúbal: 09:00–19:00
INSERT INTO HorarioClinica VALUES
  ('Setúbal', 'segunda', '09:00:00', '19:00:00'),
  ('Setúbal', 'terça',   '09:00:00', '19:00:00'),
  ('Setúbal', 'quarta',  '09:00:00', '19:00:00'),
  ('Setúbal', 'quinta',  '09:00:00', '19:00:00'),
  ('Setúbal', 'sexta',   '09:00:00', '17:00:00');

-- Cascais: 08:30–18:30
INSERT INTO HorarioClinica VALUES
  ('Cascais', 'segunda', '08:30:00', '18:30:00'),
  ('Cascais', 'terça',   '08:30:00', '18:30:00'),
  ('Cascais', 'quarta',  '08:30:00', '18:30:00'),
  ('Cascais', 'quinta',  '08:30:00', '18:30:00'),
  ('Cascais', 'sexta',   '08:30:00', '17:00:00');



--  CUIDADOS DISPONÍVEIS POR DIA (HorarioClinica_CategoriaCuidado)


-- Lisboa: categorias de cuidado disponibilizadas por dia.
INSERT INTO HorarioClinica_CategoriaCuidado VALUES
  ('Lisboa','segunda','CONS'), ('Lisboa','segunda','ECD'),  ('Lisboa','segunda','MED'),
  ('Lisboa','segunda','ENF'),  ('Lisboa','segunda','REA'),  ('Lisboa','segunda','PSI'),
  ('Lisboa','terça',  'CONS'), ('Lisboa','terça',  'ECD'),  ('Lisboa','terça',  'CIR'),
  ('Lisboa','terça',  'MED'),  ('Lisboa','terça',  'ENF'), ('Lisboa','terça',  'PSI'),
  ('Lisboa','quarta', 'CONS'), ('Lisboa','quarta', 'ECD'),  ('Lisboa','quarta', 'REA'),
  ('Lisboa','quarta', 'PSI'),  ('Lisboa','quarta', 'ENF'),
  ('Lisboa','quinta', 'CONS'), ('Lisboa','quinta', 'ECD'),  ('Lisboa','quinta', 'MED'),
  ('Lisboa','quinta', 'CIR'),  ('Lisboa','quinta', 'ENF'),
  ('Lisboa','sexta',  'CONS'), ('Lisboa','sexta',  'ECD'),  ('Lisboa','sexta',  'MED');

-- Setúbal
INSERT INTO HorarioClinica_CategoriaCuidado VALUES
  ('Setúbal','segunda','CONS'), ('Setúbal','segunda','ECD'), ('Setúbal','segunda','MED'),
  ('Setúbal','terça',  'CONS'), ('Setúbal','terça',  'ENF'), ('Setúbal','terça',  'REA'),
  ('Setúbal','quarta', 'CONS'), ('Setúbal','quarta', 'ECD'), ('Setúbal','quarta', 'PSI'),
  ('Setúbal','quinta', 'CONS'), ('Setúbal','quinta', 'MED'), ('Setúbal','quinta', 'ENF'),
  ('Setúbal','sexta',  'CONS'), ('Setúbal','sexta',  'ECD'), ('Setúbal','sexta',  'MED');

-- Cascais
INSERT INTO HorarioClinica_CategoriaCuidado VALUES
  ('Cascais','segunda','CONS'), ('Cascais','segunda','REA'), ('Cascais','segunda','MED'),
  ('Cascais','terça',  'CONS'), ('Cascais','terça',  'ECD'), ('Cascais','terça',  'PSI'),
  ('Cascais','quarta', 'CONS'), ('Cascais','quarta', 'ENF'), ('Cascais','quarta', 'MED'),
  ('Cascais','quinta', 'CONS'), ('Cascais','quinta', 'ECD'), ('Cascais','quinta', 'REA'),
  ('Cascais','sexta',  'CONS'), ('Cascais','sexta',  'MED');



-- ESPECIALIDADES

INSERT INTO Especialidade (nome) VALUES
  ('Cardiologia'),          -- 1
  ('Pediatria'),            -- 2
  ('Ortopedia'),            -- 3
  ('Radiologia'),           -- 4
  ('Medicina Geral e Familiar'), -- 5
  ('Anestesiologia'),       -- 6
  ('Fisioterapia Respiratória'), -- 7
  ('Psiquiatria'),          -- 8
  ('Análises Clínicas'),    -- 9
  ('Cirurgia Geral');       -- 10



--  PROFISSIONAIS DE SAÚDE

INSERT INTO Profissional
  (nome_completo, nome_clinico, nif, num_documento, data_nascimento,
   genero, fotografia, email, telefone, morada, categoria, num_carteira, estado)
VALUES
  -- Médico Cardiologista (Lisboa)
  ('Ana Margarida Ferreira', 'Dra. Ferreira', '123456789', 'CC12345678',
   '1975-03-12', 'feminino', NULL,
   'ana.ferreira@nexumvitae.pt', '912345678',
   'Rua das Flores 10, Lisboa', 'Médico', 'OM12345', 'Ativo'),

  -- Enfermeiro (Lisboa e Setúbal)
  ('Carlos Eduardo Mota', 'Enf. Mota', '234567890', 'CC23456789',
   '1985-07-22', 'masculino', NULL,
   'carlos.mota@nexumvitae.pt', '923456789',
   'Av. da República 50, Lisboa', 'Enfermeiro', 'OE23456', 'Ativo'),

  -- Médico de Medicina Geral (Setúbal)
  ('Sofia Isabel Rodrigues', 'Dra. Rodrigues', '345678901', 'CC34567890',
   '1980-11-05', 'feminino', NULL,
   'sofia.rodrigues@nexumvitae.pt', '934567890',
   'Rua do Bocage 20, Setúbal', 'Médico', 'OM34567', 'Ativo'),

  -- Fisioterapeuta (Cascais)
  ('Bruno Alexandre Costa', 'Fisioterap. Costa', '456789012', 'CC45678901',
   '1990-04-18', 'masculino', NULL,
   'bruno.costa@nexumvitae.pt', '945678901',
   'Rua da Cascata 5, Cascais', 'Fisioterapeuta', 'OF45678', 'Ativo'),

  -- Psicólogo (Lisboa e Cascais)
  ('Mariana Santos Lopes', 'Psic. Lopes', '567890123', 'CC56789012',
   '1988-09-30', 'feminino', NULL,
   'mariana.lopes@nexumvitae.pt', '956789012',
   'Rua da Paz 8, Lisboa', 'Psicólogo', 'OPsi56789', 'Ativo'),

  -- Técnico de Diagnóstico (Lisboa)
  ('Rui Miguel Nunes', 'Téc. Nunes', '678901234', 'CC67890123',
   '1983-02-14', 'masculino', NULL,
   'rui.nunes@nexumvitae.pt', '967890123',
   'Travessa do Carmo 3, Lisboa',
   'Técnico Superior de Diagnóstico e Terapêutica', 'TSDT67890', 'Ativo');



-- ESPECIALIDADES DOS PROFISSIONAIS

-- Profissional 1 (Cardiologista): Cardiologia (principal)
INSERT INTO Profissional_Especialidade VALUES (1, 1, 1); -- Cardiologia, principal

-- Profissional 3 (Médico MGF): Medicina Geral (principal)
INSERT INTO Profissional_Especialidade VALUES (3, 5, 1); -- MGF, principal

-- Profissional 4 (Fisioterapeuta): Fisioterapia Resp. (principal)
INSERT INTO Profissional_Especialidade VALUES (4, 7, 1); -- Fisioterapia, principal

-- Profissional 6 (TSDT): Análises Clínicas (principal)
INSERT INTO Profissional_Especialidade VALUES (6, 9, 1); -- Análises, principal



-- AFETAÇÕES (profissional <-> clínica)

INSERT INTO Afetacao VALUES
  (1, 'Lisboa',  'contrato de trabalho'),  -- Ana Ferreira em Lisboa
  (2, 'Lisboa',  'contrato de trabalho'),  -- Carlos Mota em Lisboa
  (2, 'Setúbal', 'prestação de serviços'), -- Carlos Mota também em Setúbal
  (3, 'Setúbal', 'contrato de trabalho'),  -- Sofia Rodrigues em Setúbal
  (4, 'Cascais', 'contrato de trabalho'),  -- Bruno Costa em Cascais
  (5, 'Lisboa',  'contrato de trabalho'),  -- Mariana Lopes em Lisboa
  (5, 'Cascais', 'avença'),                -- Mariana Lopes também em Cascais
  (6, 'Lisboa',  'contrato de trabalho');  -- Rui Nunes em Lisboa



-- TURNOS DOS PROFISSIONAIS

INSERT INTO Turno VALUES
  -- Ana Ferreira: seg/ter/qui manhã em Lisboa
  (1, 'Lisboa', 'segunda', '09:00:00', '13:00:00'),
  (1, 'Lisboa', 'terça',   '09:00:00', '13:00:00'),
  (1, 'Lisboa', 'quarta',  '09:00:00', '13:00:00'),
  (1, 'Lisboa', 'quinta',  '14:00:00', '18:00:00'),
  -- Carlos Mota: todas as manhãs em Lisboa
  (2, 'Lisboa',  'segunda', '08:00:00', '14:00:00'),
  (2, 'Lisboa',  'terça',   '08:00:00', '14:00:00'),
  (2, 'Lisboa',  'quarta',  '08:00:00', '14:00:00'),
  -- Carlos Mota: tardes em Setúbal (turnos não sobrepostos)
  (2, 'Setúbal', 'segunda', '15:00:00', '19:00:00'),
  (2, 'Setúbal', 'quarta',  '15:00:00', '19:00:00'),
  -- Sofia Rodrigues: todos os dias em Setúbal
  (3, 'Setúbal', 'segunda', '09:00:00', '17:00:00'),
  (3, 'Setúbal', 'terça',   '09:00:00', '17:00:00'),
  (3, 'Setúbal', 'quarta',  '09:00:00', '17:00:00'),
  (3, 'Setúbal', 'quinta',  '09:00:00', '17:00:00'),
  (3, 'Setúbal', 'sexta',   '09:00:00', '15:00:00'),
  -- Bruno Costa: todos os dias em Cascais
  (4, 'Cascais', 'segunda', '09:00:00', '17:00:00'),
  (4, 'Cascais', 'terça',   '09:00:00', '17:00:00'),
  (4, 'Cascais', 'quarta',  '09:00:00', '17:00:00'),
  (4, 'Cascais', 'quinta',  '09:00:00', '17:00:00'),
  -- Mariana Lopes: manhãs em Lisboa, tardes em Cascais
  (5, 'Lisboa',  'segunda', '09:00:00', '13:00:00'),
  (5, 'Lisboa',  'terça',   '09:00:00', '13:00:00'),
  (5, 'Cascais', 'quarta',  '14:00:00', '18:00:00'),
  (5, 'Cascais', 'quinta',  '14:00:00', '18:00:00'),
  -- Rui Nunes: seg a qui em Lisboa
  (6, 'Lisboa', 'segunda', '08:00:00', '16:00:00'),
  (6, 'Lisboa', 'terça',   '08:00:00', '16:00:00'),
  (6, 'Lisboa', 'quarta',  '08:00:00', '16:00:00'),
  (6, 'Lisboa', 'quinta',  '08:00:00', '16:00:00');



-- UTENTES

INSERT INTO Utente
  (num_sns, nome, data_nascimento, genero, grupo_sanguineo, fator_rh,
   nif, telefone, email, rua, codigo_postal,
   distrito, concelho, freguesia,
   contacto_nome, contacto_grau, contacto_telefone)
VALUES
  ('100000001', 'João Pedro Alves', '1990-05-15', 'masculino',
   'A', '+', '111111111', '911111111', 'joao.alves@email.pt',
   'Rua do Ouro 25', '1100-061',
   'Lisboa', 'Lisboa', 'Santa Maria Maior',
   'Maria Alves', 'mãe', '911111112'),

  ('100000002', 'Beatriz Carvalho', '1985-08-20', 'feminino',
   'O', '-', '222222222', '922222222', 'beatriz.carvalho@email.pt',
   'Av. Almirante Reis 80', '1150-021',
   'Lisboa', 'Lisboa', 'Arroios',
   'Pedro Carvalho', 'cônjuge', '922222223'),

  ('100000003', 'Manuel Ferreira Santos', '1972-12-01', 'masculino',
   'B', '+', '333333333', '933333333', 'manuel.santos@email.pt',
   'Rua do Sado 12', '2900-100',
   'Setúbal', 'Setúbal', 'São Sebastião',
   'Luísa Santos', 'cônjuge', '933333334'),

  ('100000004', 'Inês Oliveira Marques', '2001-03-27', 'feminino',
   'AB', '+', '444444444', '944444444', 'ines.marques@email.pt',
   'Rua da Cascata 10', '2750-100',
   'Lisboa', 'Cascais', 'Cascais e Estoril',
   'António Marques', 'pai', '944444445'),

  ('100000005', 'Ricardo Nuno Fonseca', '1965-07-10', 'masculino',
   'A', '-', '555555555', '955555555', 'ricardo.fonseca@email.pt',
   'Travessa das Amoreiras 3', '1250-010',
   'Lisboa', 'Lisboa', 'Santo António',
   'Teresa Fonseca', 'cônjuge', '955555556');



-- PREFERÊNCIAS CULTURAIS/LINGUÍSTICAS (atributo multivalor)

INSERT INTO Utente_PreferenciaCultural (num_sns, preferencia) VALUES
  ('100000001', 'Idioma preferencial: português'),
  ('100000002', 'Idioma preferencial: inglês'),
  ('100000003', 'Preferência alimentar vegetariana'),
  ('100000004', 'Idioma preferencial: português'),
  ('100000005', 'Necessita de comunicação em linguagem simples');



-- ANTECEDENTES DOS UTENTES

INSERT INTO Antecedente VALUES
  ('100000001', 1, 'alergia',       'Alergia a morangos',           '2005-06-10'),
  ('100000001', 2, 'doenca_cronica','Hipertensão arterial',           '2015-01-01'),
  ('100000002', 1, 'cirurgico',     'Apendicectomia',                 '2010-03-15'),
  ('100000002', 2, 'familiar',      'Diabetes tipo 2',  NULL),
  ('100000003', 1, 'habito',        'Fumador (10 cigarros/dia)',       '2000-01-01'),
  ('100000003', 2, 'doenca_cronica','Diabetes tipo 1',                '2018-05-20'),
  ('100000004', 1, 'alergia',       'Intolerância à lactose',         '2010-09-01'),
  ('100000005', 1, 'cirurgico',     'Hérnia inguinal (lado esquerdo)','2012-11-20'),
  ('100000005', 2, 'habito',        'Exfumador',    '2020-01-01');



-- DIAGNÓSTICOS ICD-11

INSERT INTO Diagnostico (codigo_icd11, descricao) VALUES
  ('BA80',  'Hipertensão arterial essencial'),
  ('5A11',  'Diabetes tipo 2'),
  ('CA22.0','Fibrilhação auricular'),
  ('FA24',  'Artrose do joelho'),
  ('MG43.0','Lombalgia'),
  ('6A80',  'Transtorno depressivo major'),
  ('MA01',  'Ansiedade generalizada');



-- MEDICAMENTOS

INSERT INTO Medicamento (nome) VALUES
  ('Lisinopril 10mg'),      -- 1
  ('Metformina 500mg'),     -- 2
  ('Atorvastatina 20mg'),   -- 3
  ('Paracetamol 1000mg'),   -- 4
  ('Ibuprofeno 400mg'),     -- 5
  ('Amoxicilina 500mg'),    -- 6
  ('Escitalopram 10mg');    -- 7



-- TIPOS DE EXAME

INSERT INTO TipoExame (nome, categoria) VALUES
  ('Radiografia Torácica',          'imagiologia'),       -- 1
  ('Ecocardiograma',                'funcional'),         -- 2
  ('Hemograma Completo',            'análises clínicas'), -- 3
  ('Glicemia em Jejum',             'análises clínicas'), -- 4
  ('Ressonância Magnética Lombar',  'imagiologia'),       -- 5
  ('Espirometria',                  'funcional'),         -- 6
  ('Colesterol Total e Frações',    'análises clínicas'); -- 7



-- VACINAS E PLANOS DE VACINAÇÃO

INSERT INTO Vacina (nome) VALUES
  ('Gripe Sazonal'),       -- 1
  ('COVID-19  Reforço'),    -- 2
  ('Hepatite B'),            -- 3
  ('Tétano-Difteria (Td)');  -- 4

INSERT INTO PlanoVacinacao (nome) VALUES
  ('Plano Nacional de Vacinação Adultos'), -- 1
  ('Programa de Vacinação Gripe Sazonal'), -- 2
  ('Plano de Vacinação do Viajante');       -- 3

INSERT INTO ItemPlano (id_plano, id_vacina, num_dose) VALUES
  (1, 2, 1), -- Plano adultos: COVID-19, 1 dose de reforço
  (1, 3, 3), -- Plano adultos: Hepatite B, 3 doses
  (1, 4, 1), -- Plano adultos: Tétano-Difteria, 1 dose de reforço
  (2, 1, 1), -- Programa gripe: Gripe, 1 dose anual
  (3, 2, 1); -- Plano do viajante: COVID-19, 1 dose

-- Utentes que seguem planos
INSERT INTO Utente_PlanoVacinacao (num_sns, id_plano) VALUES
  ('100000001', 1),
  ('100000001', 2),
  ('100000003', 1),
  ('100000003', 2),
  ('100000004', 1),
  ('100000005', 1);



-- 16. ATOS MÉDICOS 


-- Ato 1: Consulta realizada em Lisboa , João Alves com Ana Ferreira
INSERT INTO AtoMedico
  (id_ato, data_hora, estado, motivo, sintomas, notas_clinicas,
   pressao_arterial, freq_cardiaca, temperatura, peso, altura,
   num_sns, localidade, codigo_categoria, id_responsavel, id_preferido)
VALUES
  (1, '2026-10-05 09:30:00', 'realizado',
   'Avaliação de hipertensão', 'Cefaleias frequentes, tonturas',
   'Tensão arterial controlada com medicação atual. Manter vigilância.',
   '145/90', 72, 36.6, 78.5, 1.75,
   '100000001', 'Lisboa', 'CONS', 1, NULL);

-- Ato 2: Consulta realizada em Setúbal ,  Manuel Santos com Sofia Rodrigues
INSERT INTO AtoMedico
  (id_ato, data_hora, estado, motivo, sintomas, notas_clinicas,
   pressao_arterial, freq_cardiaca, temperatura, peso, altura,
   num_sns, localidade, codigo_categoria, id_responsavel, id_preferido)
VALUES
  (2, '2026-10-12 10:00:00', 'realizado',
   'Controlo de diabetes', 'Poliúria, fadiga',
   'Glicemia em jejum 160 mg/dL. Reforçar adesão terapêutica.',
   '130/80', 68, 36.5, 92.0, 1.72,
   '100000003', 'Setúbal', 'CONS', 3, 3);

-- Ato 3: Fisioterapia realizada em Cascais , Inês Marques com Bruno Costa
INSERT INTO AtoMedico
  (id_ato, data_hora, estado, motivo, sintomas, notas_clinicas,
   pressao_arterial, freq_cardiaca, temperatura, peso, altura,
   num_sns, localidade, codigo_categoria, id_responsavel, id_preferido)
VALUES
  (3, '2026-10-15 14:00:00', 'realizado',
   'Reabilitação pós-fratura do tornozelo', 'Dificuldade na marcha',
   'Boa evolução. Iniciar treino propriocetivo.',
   '110/70', 65, 36.4, 58.0, 1.65,
   '100000004', 'Cascais', 'REA', 4, NULL);

-- Ato 4: Consulta agendada em Lisboa , Beatriz Carvalho com Ana Ferreira
INSERT INTO AtoMedico
  (id_ato, data_hora, estado, motivo,
   num_sns, localidade, codigo_categoria, id_responsavel, id_preferido)
VALUES
  (4, '2026-11-18 09:00:00', 'agendado',
   'Avaliação cardiológica de rotina',
   '100000002', 'Lisboa', 'CONS', 1, 1);

-- Ato 5: Medicina preventiva agendada em Setúbal , Manuel Santos
INSERT INTO AtoMedico
  (id_ato, data_hora, estado, motivo,
   num_sns, localidade, codigo_categoria, id_responsavel, id_preferido)
VALUES
  (5, '2026-11-20 11:00:00', 'agendado',
   'Check-up anual',
   '100000003', 'Setúbal', 'MED', 3, NULL);

-- Ato 6: Consulta cancelada em Lisboa ,Ricardo Fonseca
INSERT INTO AtoMedico
  (id_ato, data_hora, estado, motivo,
   num_sns, localidade, codigo_categoria, id_responsavel, id_preferido)
VALUES
  (6, '2026-10-20 15:00:00', 'cancelado',
   'Avaliação psicológica',
   '100000005', 'Lisboa', 'PSI', 5, NULL);



-- PARTICIPANTES NOS ATOS

-- No ato 1 (consulta Lisboa), Carlos Mota (enfermeiro) também participa
INSERT INTO AtoMedico_Profissional VALUES (1, 2, 'Enfermeiro de apoio');
-- No ato 2 (consulta Setúbal), Carlos Mota também participou
INSERT INTO AtoMedico_Profissional VALUES (2, 2, 'Enfermeiro de apoio');
-- No ato 3 (fisioterapia em Cascais), Mariana Lopes presta apoio psicossocial
INSERT INTO AtoMedico_Profissional VALUES (3, 5, 'Apoio psicossocial');



-- DIAGNÓSTICOS DOS ATOS REALIZADOS

INSERT INTO AtoMedico_Diagnostico VALUES
  (1, 'BA80'),   -- Hipertensão
  (2, '5A11'),   -- Diabetes
  (3, 'MG43.0'); -- Lombalgia



-- PRESCRIÇÕES

INSERT INTO Prescricao VALUES
  (1, 1, '10mg', '1 comprimido em jejum', 90,  1), -- Lisinopril para João
  (1, 2, '20mg', '1 comprimido ao jantar', 90, 3), -- Atorvastatina para João
  (2, 1, '500mg','1 comprimido às refeições, 3x/dia', 180, 2); -- Metformina para Manuel



-- 20. REQUISIÇÕES DE EXAMES

INSERT INTO RequisicaoExame
  (id_ato, id_tipo_exame, resultado, ficheiro_relatorio, id_ato_realizacao)
VALUES
  -- Ato 1 requisita ecocardiograma e hemograma, ainda não realizados
  (1, 2, NULL, NULL, NULL),
  (1, 3, 'Hemograma normal. Anemia ligeira.', 'hemograma_joao_2026.pdf', 1),
  -- Ato 2 requisita glicemia e colesterol
  (2, 4, 'Glicemia 160 mg/dL .', NULL, 2),
  (2, 7, 'Colesterol total 210 mg/dL.', NULL, 2);



-- ADMINISTRAÇÃO DE VACINAS

-- Três administrações de demonstração em atos realizados.
INSERT INTO Administracao (id_ato, id_vacina, dose) VALUES
  (1, 1, 1), -- João Alves: vacina da gripe
  (2, 2, 1), -- Manuel Santos: reforço COVID-19
  (3, 3, 1); -- Inês Marques: primeira dose de Hepatite B



-- AVALIAÇÕES

-- João Alves avalia o ato 1 
INSERT INTO Avaliacao VALUES (1, '2026-10-05 20:00:00', 'Excelente atendimento, muito profissional.', 'adorei');
-- Manuel Santos avalia o ato 2
INSERT INTO Avaliacao VALUES (2, '2026-10-12 18:30:00', 'Boa consulta, médica muito atenciosa.', 'gostei');
-- Inês Marques avalia o ato 3
INSERT INTO Avaliacao VALUES (3, '2026-10-15 20:00:00', 'A fisioterapia foi clara e ajudou na recuperação.', 'gostei');



-- RIA 1: confirmar que cada clínica tem os cinco dias úteis definidos.
CALL sp_validar_horarios_clinicas();

