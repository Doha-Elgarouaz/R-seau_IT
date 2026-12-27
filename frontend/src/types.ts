export type RoleUtilisateur = 'CANDIDAT' | 'RESP_ENTREPRISE' | 'ADMIN';
export type StatutContenu = 'PUBLIE' | 'SIGNALE' | 'MASQUE';
export type TypeOffre = 'EMPLOI' | 'STAGE' | 'COLLABORATION';
export type TypeEvenement = 'HACKATHON' | 'CONFERENCE' | 'MEETUP' | 'ATELIER';
export type StatutCandidature =
  | 'EN_ATTENTE'
  | 'EN_COURS_EXAMEN'
  | 'PRESELECTIONNEE'
  | 'ENTRETIEN'
  | 'ACCEPTEE'
  | 'REFUSEE'
  | 'RETIREE';
export type VisibiliteSalon = 'PUBLIC' | 'PRIVE';
export type StatutAdhesion = 'EN_ATTENTE' | 'APPROUVEE' | 'REFUSEE';
export type StatutSession = 'ACTIVE' | 'CLOTUREE';

export interface AuthUser {
  token: string;
  userId: number;
  nom: string;
  email: string;
  role: RoleUtilisateur;
}

export interface UserProfile {
  id: number;
  nom: string;
  email: string;
  role: RoleUtilisateur;
  dateInscription: string;
  titreProfil: string | null;
  bio: string | null;
  competences: string | null;
  githubUrl: string | null;
  linkedinUrl: string | null;
  projets: string | null;
}

export interface TalentProfile {
  id: number;
  nom: string;
  titreProfil: string | null;
  bio: string | null;
  competences: string | null;
  githubUrl: string | null;
  linkedinUrl: string | null;
  projets: string | null;
}

export interface CommentItem {
  id: number;
  postId: number;
  auteurId: number;
  auteurNom: string;
  auteurRole: RoleUtilisateur;
  texte: string;
  dateCommentaire: string;
  statut: StatutContenu;
}

export interface PostItem {
  id: number;
  auteurId: number;
  auteurNom: string;
  auteurRole: RoleUtilisateur;
  contenu: string;
  datePublication: string;
  statut: StatutContenu;
  estOffre: boolean;
  commentaires: CommentItem[];
}

export interface OffreItem {
  id: number;
  auteurId: number;
  auteurNom: string;
  titre: string;
  contenu: string;
  type: TypeOffre;
  dateLimite: string;
  ouverte: boolean;
  datePublication: string;
  statut: StatutContenu;
  nombreCandidatures: number;
  localisation: string | null;
  duree: string | null;
  competencesRequises: string | null;
}

export interface CandidatureItem {
  id: number;
  offreId: number;
  offreTitre: string;
  offreType: TypeOffre;
  candidatId: number;
  candidatNom: string;
  candidatTitreProfil: string | null;
  candidatCompetences: string | null;
  candidatGithubUrl: string | null;
  candidatLinkedinUrl: string | null;
  dateEnvoi: string;
  cv: string;
  message: string;
  statut: StatutCandidature;
  dateEntretien: string | null;
  noteRecruteur: string | null;
}

export interface MatchAnalysis {
  offreId: number;
  offreTitre: string;
  score: number;
  competencesCorrespondantes: string[];
  competencesManquantes: string[];
  pointsForts: string[];
  conseilIA: string;
}

export interface OffreRecommandation {
  offre: OffreItem;
  matching: MatchAnalysis;
}

export interface NotificationItem {
  id: number;
  contenu: string;
  lue: boolean;
  dateCreation: string;
}

export interface SalonItem {
  id: number;
  createurId: number;
  createurNom: string;
  nom: string;
  theme: string;
  visibilite: VisibiliteSalon;
  dateCreation: string;
  statut: string;
  monStatutAdhesion: StatutAdhesion | null;
  nombreMembres: number;
  nombreMessages: number;
  derniereActivite: string;
}

export interface AdhesionItem {
  utilisateurId: number;
  utilisateurNom: string;
  salonId: number;
  dateAdhesion: string;
  statut: StatutAdhesion;
}

export interface SessionChatItem {
  id: number;
  salonId: number;
  dateDebut: string;
  dateFin: string | null;
  statut: StatutSession;
}

export interface MessageItem {
  id: number;
  sessionId: number;
  emetteurId: number | null;
  emetteurNom: string;
  contenu: string;
  dateMessage: string;
  estGenereParIA: boolean;
}

export interface AssistantResponse {
  disponible: boolean;
  fournisseur: string;
  avertissement: string | null;
  messageIA: MessageItem | null;
}

export interface SignalementItem {
  typeContenu: 'POST' | 'COMMENTAIRE' | 'SALON';
  id: number;
  auteurNom: string;
  extrait: string;
  date: string;
  statut: string;
}

export interface ModerationQueue {
  posts: SignalementItem[];
  commentaires: SignalementItem[];
  salons: SignalementItem[];
}

export interface EvenementItem {
  id: number;
  auteurId: number;
  auteurNom: string;
  titre: string;
  contenu: string;
  typeEvenement: TypeEvenement;
  dateEvenement: string;
  lieu: string;
  lienVisio: string | null;
  capaciteMax: number | null;
  nombreParticipants: number;
  inscrit: boolean;
  datePublication: string;
  statut: StatutContenu;
}
