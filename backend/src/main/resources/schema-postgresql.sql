-- Modèle physique de données (Tableau 15 du rapport PFA + enrichissements métier)
-- Référence SQL PostgreSQL

CREATE TABLE IF NOT EXISTS utilisateur (
    id_utilisateur BIGSERIAL PRIMARY KEY,
    nom VARCHAR(120) NOT NULL,
    role VARCHAR(30) NOT NULL CHECK (role IN ('CANDIDAT', 'RESP_ENTREPRISE', 'ADMIN')),
    titre_profil VARCHAR(160),
    bio TEXT,
    competences VARCHAR(600),
    github_url VARCHAR(250),
    linkedin_url VARCHAR(250),
    projets TEXT
);

CREATE TABLE IF NOT EXISTS compte (
    id_utilisateur BIGINT PRIMARY KEY REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE,
    email VARCHAR(180) NOT NULL UNIQUE,
    mot_de_passe_hash VARCHAR(255) NOT NULL,
    date_inscription TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS post (
    id_post BIGSERIAL PRIMARY KEY,
    id_auteur BIGINT NOT NULL REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE,
    contenu TEXT NOT NULL,
    date_publication TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    statut VARCHAR(20) NOT NULL CHECK (statut IN ('PUBLIE', 'SIGNALE', 'MASQUE'))
);

CREATE TABLE IF NOT EXISTS offre (
    id_post BIGINT PRIMARY KEY REFERENCES post(id_post) ON DELETE CASCADE,
    titre VARCHAR(200) NOT NULL,
    type VARCHAR(30) NOT NULL CHECK (type IN ('EMPLOI', 'STAGE', 'COLLABORATION')),
    date_limite DATE NOT NULL,
    localisation VARCHAR(120),
    duree VARCHAR(80),
    competences_requises VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS commentaire (
    id_commentaire BIGSERIAL PRIMARY KEY,
    id_post BIGINT NOT NULL REFERENCES post(id_post) ON DELETE CASCADE,
    id_auteur BIGINT NOT NULL REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE,
    texte TEXT NOT NULL,
    date_commentaire TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    statut VARCHAR(20) NOT NULL CHECK (statut IN ('PUBLIE', 'SIGNALE', 'MASQUE'))
);

CREATE TABLE IF NOT EXISTS candidature (
    id_candidature BIGSERIAL PRIMARY KEY,
    id_offre BIGINT NOT NULL REFERENCES offre(id_post) ON DELETE CASCADE,
    id_utilisateur BIGINT NOT NULL REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE,
    date_envoi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cv VARCHAR(500) NOT NULL,
    message TEXT,
    statut VARCHAR(30) NOT NULL CHECK (statut IN ('EN_ATTENTE', 'EN_COURS_EXAMEN', 'PRESELECTIONNEE', 'ENTRETIEN', 'ACCEPTEE', 'REFUSEE', 'RETIREE')),
    date_entretien TIMESTAMP,
    note_recruteur VARCHAR(500),
    CONSTRAINT uq_candidature_offre_utilisateur UNIQUE (id_offre, id_utilisateur)
);

CREATE TABLE IF NOT EXISTS salon (
    id_salon BIGSERIAL PRIMARY KEY,
    id_createur BIGINT NOT NULL REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE,
    nom VARCHAR(120) NOT NULL,
    theme VARCHAR(150) NOT NULL,
    visibilite VARCHAR(20) NOT NULL CHECK (visibilite IN ('PUBLIC', 'PRIVE')),
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    statut VARCHAR(20) NOT NULL CHECK (statut IN ('ACTIF', 'SIGNALE', 'MASQUE'))
);

CREATE TABLE IF NOT EXISTS adhesion_salon (
    id_utilisateur BIGINT NOT NULL REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE,
    id_salon BIGINT NOT NULL REFERENCES salon(id_salon) ON DELETE CASCADE,
    date_adhesion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    statut VARCHAR(20) NOT NULL CHECK (statut IN ('EN_ATTENTE', 'APPROUVEE', 'REFUSEE')),
    PRIMARY KEY (id_utilisateur, id_salon)
);

CREATE TABLE IF NOT EXISTS session_chat (
    id_session BIGSERIAL PRIMARY KEY,
    id_salon BIGINT NOT NULL REFERENCES salon(id_salon) ON DELETE CASCADE,
    date_debut TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_fin TIMESTAMP,
    statut VARCHAR(20) NOT NULL CHECK (statut IN ('ACTIVE', 'CLOTUREE'))
);

CREATE TABLE IF NOT EXISTS message (
    id_message BIGSERIAL PRIMARY KEY,
    id_session BIGINT NOT NULL REFERENCES session_chat(id_session) ON DELETE CASCADE,
    id_emetteur BIGINT REFERENCES utilisateur(id_utilisateur) ON DELETE SET NULL,
    contenu TEXT NOT NULL,
    date_message TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    est_genere_par_ia BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS reception_message (
    id_message BIGINT NOT NULL REFERENCES message(id_message) ON DELETE CASCADE,
    id_utilisateur BIGINT NOT NULL REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE,
    date_lecture TIMESTAMP,
    PRIMARY KEY (id_message, id_utilisateur)
);
