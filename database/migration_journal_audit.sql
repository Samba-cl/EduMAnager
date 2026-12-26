-- Repeatable migration for the EduManager audit journal.
CREATE TABLE IF NOT EXISTS journal_audit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_user_id INT NULL,
    entity_table VARCHAR(64) NOT NULL,
    operation ENUM('INSERT','UPDATE','DELETE') NOT NULL,
    entity_id VARCHAR(80) NOT NULL,
    occurred_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_audit_date (occurred_at),
    KEY idx_audit_actor_date (actor_user_id, occurred_at),
    KEY idx_audit_entity (entity_table, entity_id)
) ENGINE=InnoDB;

DELIMITER $$
DROP TRIGGER IF EXISTS trg_audit_utilisateurs_ins$$
CREATE TRIGGER trg_audit_utilisateurs_ins AFTER INSERT ON utilisateurs FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'utilisateurs', 'INSERT', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_utilisateurs_upd$$
CREATE TRIGGER trg_audit_utilisateurs_upd AFTER UPDATE ON utilisateurs FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'utilisateurs', 'UPDATE', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_utilisateurs_del$$
CREATE TRIGGER trg_audit_utilisateurs_del AFTER DELETE ON utilisateurs FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'utilisateurs', 'DELETE', CAST(OLD.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_formations_ins$$
CREATE TRIGGER trg_audit_formations_ins AFTER INSERT ON formations FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'formations', 'INSERT', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_formations_upd$$
CREATE TRIGGER trg_audit_formations_upd AFTER UPDATE ON formations FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'formations', 'UPDATE', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_formations_del$$
CREATE TRIGGER trg_audit_formations_del AFTER DELETE ON formations FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'formations', 'DELETE', CAST(OLD.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_formateurs_ins$$
CREATE TRIGGER trg_audit_formateurs_ins AFTER INSERT ON formateurs FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'formateurs', 'INSERT', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_formateurs_upd$$
CREATE TRIGGER trg_audit_formateurs_upd AFTER UPDATE ON formateurs FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'formateurs', 'UPDATE', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_formateurs_del$$
CREATE TRIGGER trg_audit_formateurs_del AFTER DELETE ON formateurs FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'formateurs', 'DELETE', CAST(OLD.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_cohortes_ins$$
CREATE TRIGGER trg_audit_cohortes_ins AFTER INSERT ON cohortes FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'cohortes', 'INSERT', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_cohortes_upd$$
CREATE TRIGGER trg_audit_cohortes_upd AFTER UPDATE ON cohortes FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'cohortes', 'UPDATE', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_cohortes_del$$
CREATE TRIGGER trg_audit_cohortes_del AFTER DELETE ON cohortes FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'cohortes', 'DELETE', CAST(OLD.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_matieres_ins$$
CREATE TRIGGER trg_audit_matieres_ins AFTER INSERT ON matieres FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'matieres', 'INSERT', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_matieres_upd$$
CREATE TRIGGER trg_audit_matieres_upd AFTER UPDATE ON matieres FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'matieres', 'UPDATE', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_matieres_del$$
CREATE TRIGGER trg_audit_matieres_del AFTER DELETE ON matieres FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'matieres', 'DELETE', CAST(OLD.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_apprenants_ins$$
CREATE TRIGGER trg_audit_apprenants_ins AFTER INSERT ON apprenants FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'apprenants', 'INSERT', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_apprenants_upd$$
CREATE TRIGGER trg_audit_apprenants_upd AFTER UPDATE ON apprenants FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'apprenants', 'UPDATE', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_apprenants_del$$
CREATE TRIGGER trg_audit_apprenants_del AFTER DELETE ON apprenants FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'apprenants', 'DELETE', CAST(OLD.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_seances_ins$$
CREATE TRIGGER trg_audit_seances_ins AFTER INSERT ON seances FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'seances', 'INSERT', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_seances_upd$$
CREATE TRIGGER trg_audit_seances_upd AFTER UPDATE ON seances FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'seances', 'UPDATE', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_seances_del$$
CREATE TRIGGER trg_audit_seances_del AFTER DELETE ON seances FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'seances', 'DELETE', CAST(OLD.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_presences_ins$$
CREATE TRIGGER trg_audit_presences_ins AFTER INSERT ON presences FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'presences', 'INSERT', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_presences_upd$$
CREATE TRIGGER trg_audit_presences_upd AFTER UPDATE ON presences FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'presences', 'UPDATE', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_presences_del$$
CREATE TRIGGER trg_audit_presences_del AFTER DELETE ON presences FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'presences', 'DELETE', CAST(OLD.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_notes_ins$$
CREATE TRIGGER trg_audit_notes_ins AFTER INSERT ON notes FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'notes', 'INSERT', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_notes_upd$$
CREATE TRIGGER trg_audit_notes_upd AFTER UPDATE ON notes FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'notes', 'UPDATE', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_notes_del$$
CREATE TRIGGER trg_audit_notes_del AFTER DELETE ON notes FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'notes', 'DELETE', CAST(OLD.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_paiements_ins$$
CREATE TRIGGER trg_audit_paiements_ins AFTER INSERT ON paiements FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'paiements', 'INSERT', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_paiements_upd$$
CREATE TRIGGER trg_audit_paiements_upd AFTER UPDATE ON paiements FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'paiements', 'UPDATE', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_paiements_del$$
CREATE TRIGGER trg_audit_paiements_del AFTER DELETE ON paiements FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'paiements', 'DELETE', CAST(OLD.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_certificats_ins$$
CREATE TRIGGER trg_audit_certificats_ins AFTER INSERT ON certificats FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'certificats', 'INSERT', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_certificats_upd$$
CREATE TRIGGER trg_audit_certificats_upd AFTER UPDATE ON certificats FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'certificats', 'UPDATE', CAST(NEW.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_certificats_del$$
CREATE TRIGGER trg_audit_certificats_del AFTER DELETE ON certificats FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'certificats', 'DELETE', CAST(OLD.id AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_inscription_ins$$
CREATE TRIGGER trg_audit_inscription_ins AFTER INSERT ON inscription FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'inscription', 'INSERT', CAST(NEW.id_inscription AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_inscription_upd$$
CREATE TRIGGER trg_audit_inscription_upd AFTER UPDATE ON inscription FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'inscription', 'UPDATE', CAST(NEW.id_inscription AS CHAR))$$

DROP TRIGGER IF EXISTS trg_audit_inscription_del$$
CREATE TRIGGER trg_audit_inscription_del AFTER DELETE ON inscription FOR EACH ROW
INSERT INTO journal_audit(actor_user_id, entity_table, operation, entity_id)
VALUES (@edumanager_actor_id, 'inscription', 'DELETE', CAST(OLD.id_inscription AS CHAR))$$
DELIMITER ;
