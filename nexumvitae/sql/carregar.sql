


USE nexumvitae;

-- [F3] Datas de referência. Os dados de demonstração da 3.ª parte usam datas
-- relativas ao dia em que o script é executado, para que as listagens
-- "semana passada", "próxima semana" e "último trimestre" tenham sempre resultados.
-- WEEKDAY(): segunda = 0 ... domingo = 6.
SET @hoje     = CURDATE();
SET @seg_ant  = @hoje - INTERVAL (WEEKDAY(@hoje) + 7) DAY;  -- segunda-feira da semana passada
SET @seg_prox = @hoje + INTERVAL (7 - WEEKDAY(@hoje)) DAY;  -- segunda-feira da próxima semana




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



-- [F3] FERIADOS NACIONAIS (as clínicas não funcionam nestes dias)

INSERT INTO Feriado (data, descricao) VALUES
  ('2026-01-01', 'Ano Novo'),
  ('2026-04-03', 'Sexta-feira Santa'),
  ('2026-04-05', 'Páscoa'),
  ('2026-04-25', 'Dia da Liberdade'),
  ('2026-05-01', 'Dia do Trabalhador'),
  ('2026-06-04', 'Corpo de Deus'),
  ('2026-06-10', 'Dia de Portugal'),
  ('2026-08-15', 'Assunção de Nossa Senhora'),
  ('2026-10-05', 'Implantação da República'),
  ('2026-11-01', 'Dia de Todos os Santos'),
  ('2026-12-01', 'Restauração da Independência'),
  ('2026-12-08', 'Imaculada Conceição'),
  ('2026-12-25', 'Natal'),
  ('2027-01-01', 'Ano Novo'),
  ('2027-03-26', 'Sexta-feira Santa'),
  ('2027-03-28', 'Páscoa'),
  ('2027-04-25', 'Dia da Liberdade'),
  ('2027-05-01', 'Dia do Trabalhador'),
  ('2027-05-27', 'Corpo de Deus'),
  ('2027-06-10', 'Dia de Portugal'),
  ('2027-08-15', 'Assunção de Nossa Senhora'),
  ('2027-10-05', 'Implantação da República'),
  ('2027-11-01', 'Dia de Todos os Santos'),
  ('2027-12-01', 'Restauração da Independência'),
  ('2027-12-08', 'Imaculada Conceição'),
  ('2027-12-25', 'Natal');


-- [F3] ESPERANÇA DE VIDA À NASCENÇA (INE, 2022-2024)

INSERT INTO ExpetativaVida (genero, anos) VALUES
  ('masculino', 78.7),
  ('feminino',  84.0),
  ('outro',     81.5);  -- valor para ambos os sexos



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

-- [F3] Utentes adicionais para cobrir os escalões etários (bebé, jovem, adulto, idoso),
-- o excesso de peso (4.7) e a expetativa de vida (4.6), incluindo um utente falecido.
INSERT INTO Utente
  (num_sns, nome, data_nascimento, genero, grupo_sanguineo, fator_rh,
   nif, telefone, email, rua, codigo_postal,
   distrito, concelho, freguesia,
   contacto_nome, contacto_grau, contacto_telefone, data_falecimento)
VALUES
  ('100000006', 'Tomás Alves', '2025-10-01', 'masculino',
   'A', '+', '666666666', NULL, NULL,
   'Rua do Ouro 25', '1100-061',
   'Lisboa', 'Lisboa', 'Santa Maria Maior',
   'João Pedro Alves', 'pai', '911111111', NULL),

  ('100000007', 'Leonor Marques', '2010-06-02', 'feminino',
   'AB', '+', '777777777', '977777777', 'leonor.marques@email.pt',
   'Rua da Cascata 10', '2750-100',
   'Lisboa', 'Cascais', 'Cascais e Estoril',
   'António Marques', 'pai', '944444445', NULL),

  ('100000008', 'Paulo Sérgio Guerreiro', '1978-02-11', 'masculino',
   'O', '+', '888888888', '988888888', 'paulo.guerreiro@email.pt',
   'Avenida Luísa Todi 200', '2900-456',
   'Setúbal', 'Setúbal', 'São Julião',
   'Cristina Guerreiro', 'cônjuge', '988888889', NULL),

  ('100000009', 'Maria da Conceição Rocha', '1934-04-03', 'feminino',
   'A', '-', '999999999', '919999999', NULL,
   'Rua de São Bento 300', '1200-821',
   'Lisboa', 'Lisboa', 'Estrela',
   'Helena Rocha', 'filho(a)', '919999998', NULL),

  ('100000010', 'Joaquim Mendes Pires', '1930-01-15', 'masculino',
   'B', '-', '101010101', NULL, NULL,
   'Rua Direita 7', '1100-200',
   'Lisboa', 'Lisboa', 'Santa Maria Maior',
   'Rosa Pires', 'filho(a)', '910101010', '2025-08-30'),

  ('100000011', 'Fernando Augusto Lopes', '1956-09-21', 'masculino',
   'O', '-', '121212121', '912121212', 'fernando.lopes@email.pt',
   'Rua da Paz 8', '1200-300',
   'Lisboa', 'Lisboa', 'Misericórdia',
   'Mariana Santos Lopes', 'filho(a)', '956789012', NULL);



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

-- [F3] Os atos 4 e 5 (agendados) passaram a usar datas da próxima semana, porque
-- um agendamento tem de ser futuro (RIA 12). Só são inseridos se o dia não for feriado (RIA 23).

-- Ato 4: Consulta agendada em Lisboa (segunda da próxima semana), Beatriz Carvalho com Ana Ferreira
INSERT INTO AtoMedico
  (id_ato, data_hora, estado, motivo,
   num_sns, localidade, codigo_categoria, id_responsavel, id_preferido)
SELECT 4, TIMESTAMP(@seg_prox, '09:00:00'), 'agendado',
       'Avaliação cardiológica de rotina',
       '100000002', 'Lisboa', 'CONS', 1, 1
  FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM Feriado WHERE data = @seg_prox);

-- Ato 5: Medicina preventiva agendada em Setúbal (quinta da próxima semana), Manuel Santos
INSERT INTO AtoMedico
  (id_ato, data_hora, estado, motivo,
   num_sns, localidade, codigo_categoria, id_responsavel, id_preferido)
SELECT 5, TIMESTAMP(@seg_prox + INTERVAL 3 DAY, '11:00:00'), 'agendado',
       'Check-up anual',
       '100000003', 'Setúbal', 'MED', 3, NULL
  FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM Feriado WHERE data = @seg_prox + INTERVAL 3 DAY);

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



-- [F3] ATOS COM DATAS RELATIVAS (3.ª parte)


-- Semana passada: atos realizados com sinais vitais e prescrições
-- (2.5 top 3 medicamentos da semana passada; 4.7 IMC atual).
INSERT INTO AtoMedico
  (id_ato, data_hora, estado, motivo, sintomas, notas_clinicas,
   pressao_arterial, freq_cardiaca, temperatura, peso, altura,
   num_sns, localidade, codigo_categoria, id_responsavel, id_preferido)
VALUES
  (7,  TIMESTAMP(@seg_ant, '10:00:00'), 'realizado',
   'Controlo de hipertensão', 'Cefaleias ocasionais',
   'Tensão arterial ainda elevada. Ajustar medicação.',
   '150/95', 75, 36.7, 80.0, 1.75,
   '100000001', 'Lisboa', 'CONS', 1, NULL),
  (8,  TIMESTAMP(@seg_ant + INTERVAL 1 DAY, '11:00:00'), 'realizado',
   'Dor de garganta e febre', 'Odinofagia, febre há 2 dias',
   'Amigdalite bacteriana. Antibioterapia.',
   '115/75', 88, 38.4, 62.0, 1.65,
   '100000002', 'Lisboa', 'CONS', 1, NULL),
  (9,  TIMESTAMP(@seg_ant + INTERVAL 2 DAY, '10:00:00'), 'realizado',
   'Controlo de diabetes', 'Cansaço',
   'Glicemia melhorou. Colesterol elevado: iniciar estatina.',
   '135/85', 70, 36.5, 95.0, 1.72,
   '100000003', 'Setúbal', 'CONS', 3, NULL),
  (10, TIMESTAMP(@seg_ant + INTERVAL 3 DAY, '10:00:00'), 'realizado',
   'Dor lombar', 'Lombalgia após esforço',
   'Contratura lombar. Analgesia e anti-inflamatório.',
   '140/88', 78, 36.6, 88.0, 1.78,
   '100000005', 'Lisboa', 'CONS', 1, NULL),
  (11, TIMESTAMP(@seg_ant + INTERVAL 4 DAY, '10:00:00'), 'realizado',
   'Avaliação de obesidade', 'Dispneia de esforço, dor nos joelhos',
   'Obesidade grau III. Encaminhar para nutrição.',
   '160/100', 90, 36.8, 120.0, 1.70,
   '100000008', 'Setúbal', 'CONS', 3, NULL),
  -- Há duas semanas: Maria da Conceição Rocha (idosa acima da esperança de vida)
  (21, TIMESTAMP(@seg_ant - INTERVAL 7 DAY, '09:00:00'), 'realizado',
   'Rastreio anual', 'Sem queixas',
   'Bom estado geral para a idade.',
   '135/80', 72, 36.4, 70.0, 1.55,
   '100000009', 'Lisboa', 'MED', 1, NULL),
  -- Antes do falecimento: Joaquim Mendes Pires
  (22, '2025-06-02 10:00:00', 'realizado',
   'Consulta de rotina', 'Fadiga',
   'Insuficiência cardíaca compensada.',
   '125/70', 64, 36.2, 68.0, 1.70,
   '100000010', 'Lisboa', 'CONS', 1, NULL);

INSERT INTO AtoMedico_Diagnostico VALUES
  (7, 'BA80'), (9, '5A11'), (10, 'MG43.0'), (11, '5A11');

-- Contagem na semana passada: Paracetamol 5, Ibuprofeno 3, Atorvastatina 3,
-- Lisinopril 1, Metformina 1, Amoxicilina 1.
INSERT INTO Prescricao (id_ato, num_linha, dosagem, posologia, duracao, id_medicamento) VALUES
  (7,  1, '10mg',   '1 comprimido em jejum',          90, 1),  -- Lisinopril
  (7,  2, '1000mg', '1 comprimido se dor, máx. 3/dia',  5, 4),  -- Paracetamol
  (8,  1, '1000mg', '1 comprimido de 8 em 8 horas',     5, 4),  -- Paracetamol
  (8,  2, '400mg',  '1 comprimido de 12 em 12 horas',   5, 5),  -- Ibuprofeno
  (8,  3, '500mg',  '1 cápsula de 8 em 8 horas',        8, 6),  -- Amoxicilina
  (9,  1, '500mg',  '1 comprimido às refeições',       90, 2),  -- Metformina
  (9,  2, '1000mg', '1 comprimido se dor',              5, 4),  -- Paracetamol
  (9,  3, '20mg',   '1 comprimido ao jantar',          90, 3),  -- Atorvastatina
  (10, 1, '20mg',   '1 comprimido ao jantar',          90, 3),  -- Atorvastatina
  (10, 2, '400mg',  '1 comprimido de 12 em 12 horas',   7, 5),  -- Ibuprofeno
  (10, 3, '1000mg', '1 comprimido de 8 em 8 horas',     7, 4),  -- Paracetamol
  (11, 1, '1000mg', '1 comprimido se dor',              5, 4),  -- Paracetamol
  (11, 2, '400mg',  '1 comprimido de 12 em 12 horas',   5, 5),  -- Ibuprofeno
  (11, 3, '20mg',   '1 comprimido ao jantar',          90, 3);  -- Atorvastatina


-- Últimos três meses: agendamentos cancelados (4.8).
-- Ricardo Fonseca tem mais cancelamentos (atos 12 e 13, além do ato 6).
INSERT INTO AtoMedico
  (id_ato, data_hora, estado, motivo,
   num_sns, localidade, codigo_categoria, id_responsavel, id_preferido)
VALUES
  (12, TIMESTAMP(@seg_ant - INTERVAL 14 DAY, '10:00:00'), 'cancelado',
   'Acompanhamento psicológico', '100000005', 'Lisboa', 'PSI',  5, NULL),
  (13, TIMESTAMP(@seg_ant - INTERVAL 28 DAY, '09:30:00'), 'cancelado',
   'Consulta de cardiologia',    '100000005', 'Lisboa', 'CONS', 1, NULL),
  (14, TIMESTAMP(@seg_ant - INTERVAL 20 DAY, '10:00:00'), 'cancelado',
   'Ecografia abdominal',        '100000002', 'Lisboa', 'ECD',  6, NULL),
  (15, TIMESTAMP(@seg_ant - INTERVAL 32 DAY, '09:00:00'), 'cancelado',
   'Vacinação',                  '100000001', 'Lisboa', 'MED',  1, NULL);


-- Próxima semana: agendamentos (4.9, 2.3, 3.1). Cada um só é inserido se o dia não for feriado.
INSERT INTO AtoMedico (id_ato, data_hora, estado, motivo, num_sns, localidade, codigo_categoria, id_responsavel)
SELECT 16, TIMESTAMP(@seg_prox + INTERVAL 3 DAY, '10:00:00'), 'agendado', 'Ecocardiograma',
       '100000001', 'Lisboa', 'ECD', 6
  FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM Feriado WHERE data = @seg_prox + INTERVAL 3 DAY);

INSERT INTO AtoMedico (id_ato, data_hora, estado, motivo, num_sns, localidade, codigo_categoria, id_responsavel)
SELECT 17, TIMESTAMP(@seg_prox, '10:00:00'), 'agendado', 'Sessão de fisioterapia',
       '100000004', 'Cascais', 'REA', 4
  FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM Feriado WHERE data = @seg_prox);

INSERT INTO AtoMedico (id_ato, data_hora, estado, motivo, num_sns, localidade, codigo_categoria, id_responsavel)
SELECT 18, TIMESTAMP(@seg_prox + INTERVAL 2 DAY, '09:00:00'), 'agendado', 'Penso e avaliação de ferida',
       '100000005', 'Lisboa', 'ENF', 2
  FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM Feriado WHERE data = @seg_prox + INTERVAL 2 DAY);

INSERT INTO AtoMedico (id_ato, data_hora, estado, motivo, num_sns, localidade, codigo_categoria, id_responsavel)
SELECT 19, TIMESTAMP(@seg_prox + INTERVAL 2 DAY, '14:00:00'), 'agendado', 'Reavaliação de obesidade',
       '100000008', 'Setúbal', 'CONS', 3
  FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM Feriado WHERE data = @seg_prox + INTERVAL 2 DAY);

INSERT INTO AtoMedico (id_ato, data_hora, estado, motivo, num_sns, localidade, codigo_categoria, id_responsavel)
SELECT 20, TIMESTAMP(@seg_prox + INTERVAL 2 DAY, '10:00:00'), 'agendado', 'Consulta de pediatria',
       '100000006', 'Lisboa', 'CONS', 1
  FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM Feriado WHERE data = @seg_prox + INTERVAL 2 DAY);



-- [F3] UTILIZADORES DA APLICAÇÃO
-- Password de demonstração de todos: 1234
-- hash = SHA-256(salt || password); o salt é derivado do username (só para os dados de demonstração;
-- a aplicação gera um salt aleatório para os utilizadores novos).

INSERT INTO Utilizador (username, password_hash, salt, perfil, num_sns, id_profissional)
SELECT d.username,
       SHA2(CONCAT(LEFT(SHA2(CONCAT('nexum:', d.username), 256), 32), '1234'), 256),
       LEFT(SHA2(CONCAT('nexum:', d.username), 256), 32),
       d.perfil, d.num_sns, d.id_profissional
  FROM (
    SELECT 'rececao'          AS username, 'rececionista' AS perfil, NULL AS num_sns, NULL AS id_profissional
    UNION ALL SELECT 'gerente',          'gerente',      NULL,        NULL
    UNION ALL SELECT 'ana.ferreira',     'profissional', NULL,        1
    UNION ALL SELECT 'carlos.mota',      'profissional', NULL,        2
    UNION ALL SELECT 'sofia.rodrigues',  'profissional', NULL,        3
    UNION ALL SELECT 'bruno.costa',      'profissional', NULL,        4
    UNION ALL SELECT 'mariana.lopes',    'profissional', NULL,        5
    UNION ALL SELECT 'rui.nunes',        'profissional', NULL,        6
    UNION ALL SELECT 'joao.alves',       'utente',       100000001,   NULL
    UNION ALL SELECT 'beatriz.carvalho', 'utente',       100000002,   NULL
    UNION ALL SELECT 'manuel.santos',    'utente',       100000003,   NULL
    UNION ALL SELECT 'ines.marques',     'utente',       100000004,   NULL
    UNION ALL SELECT 'ricardo.fonseca',  'utente',       100000005,   NULL
    UNION ALL SELECT 'paulo.guerreiro',  'utente',       100000008,   NULL
  ) AS d;



-- RIA 1: confirmar que cada clínica tem os cinco dias úteis definidos.
CALL sp_validar_horarios_clinicas();

