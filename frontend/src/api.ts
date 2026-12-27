import {
  AdhesionItem,
  AssistantResponse,
  AuthUser,
  CandidatureItem,
  CommentItem,
  EvenementItem,
  MatchAnalysis,
  MessageItem,
  ModerationQueue,
  NotificationItem,
  OffreItem,
  OffreRecommandation,
  PostItem,
  RoleUtilisateur,
  SalonItem,
  SessionChatItem,
  TalentProfile,
  TypeEvenement,
  TypeOffre,
  UserProfile,
  VisibiliteSalon,
} from './types';

const API_BASE = '/api';

async function request<T>(path: string, options: RequestInit = {}, token?: string): Promise<T> {
  const headers = new Headers(options.headers);
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  if (!(options.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  const res = await fetch(`${API_BASE}${path}`, { ...options, headers });
  if (res.status === 204) {
    return undefined as T;
  }
  const text = await res.text();
  let data: { message?: string } | null = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = null;
    }
  }
  if (!res.ok) {
    if (res.status === 401 && token) {
      window.dispatchEvent(new CustomEvent('itnetwork:unauthorized'));
    }
    if (res.status >= 500 && !data?.message) {
      throw new Error('Serveur back-end injoignable sur le port 8080. Démarrez Spring Boot.');
    }
    throw new Error(data?.message || `Erreur HTTP ${res.status}`);
  }
  return data as T;
}

export const api = {
  // Auth & Profil enrichi
  login: (email: string, motDePasse: string) =>
    request<AuthUser>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, motDePasse }),
    }),
  register: (nom: string, email: string, motDePasse: string, role: RoleUtilisateur) =>
    request<AuthUser>('/auth/register', {
      method: 'POST',
      body: JSON.stringify({ nom, email, motDePasse, role }),
    }),
  getProfile: (token: string) => request<UserProfile>('/auth/me', {}, token),
  updateProfile: (
    payload: {
      nom: string;
      titreProfil?: string;
      bio?: string;
      competences?: string;
      githubUrl?: string;
      linkedinUrl?: string;
      projets?: string;
    },
    token: string
  ) => request<UserProfile>('/auth/me', { method: 'PUT', body: JSON.stringify(payload) }, token),
  extractSkillsFromCv: (cv: File, token: string) => {
    const formData = new FormData();
    formData.append('cv', cv);
    return request<{ competences: string[] }>('/auth/me/cv-extract', {
      method: 'POST',
      body: formData,
    }, token);
  },

  // Recherche de talents (Recruteur / Admin)
  searchTalents: (tech: string, token: string) =>
    request<TalentProfile[]>(`/talents?tech=${encodeURIComponent(tech)}`, {}, token),

  // Posts & Commentaires
  getPosts: () => request<PostItem[]>('/posts'),
  createPost: (contenu: string, token: string) =>
    request<PostItem>('/posts', { method: 'POST', body: JSON.stringify({ contenu }) }, token),
  addComment: (postId: number, texte: string, token: string) =>
    request<CommentItem>(`/posts/${postId}/commentaires`, {
      method: 'POST',
      body: JSON.stringify({ texte }),
    }, token),
  signalerPost: (postId: number, token: string) =>
    request<void>(`/posts/${postId}/signaler`, { method: 'POST' }, token),
  signalerCommentaire: (commentId: number, token: string) =>
    request<void>(`/posts/commentaires/${commentId}/signaler`, { method: 'POST' }, token),

  // Offres, Matching IA & Candidatures
  getOffres: (type?: TypeOffre | '') =>
    request<OffreItem[]>(type ? `/offres?type=${type}` : '/offres'),
  getMesOffres: (token: string) => request<OffreItem[]>('/offres/mes-offres', {}, token),
  getRecommandations: (token: string) =>
    request<OffreRecommandation[]>('/offres/recommandations', {}, token),
  getMatching: (offreId: number, token: string) =>
    request<MatchAnalysis>(`/offres/${offreId}/matching`, {}, token),
  createOffre: (
    payload: {
      titre: string;
      contenu: string;
      type: TypeOffre;
      dateLimite: string;
      localisation?: string;
      duree?: string;
      competencesRequises?: string;
    },
    token: string
  ) => request<OffreItem>('/offres', { method: 'POST', body: JSON.stringify(payload) }, token),
  postuler: (offreId: number, cv: File, message: string, token: string) => {
    const formData = new FormData();
    formData.append('cv', cv);
    formData.append('message', message);
    return request<CandidatureItem>(`/candidatures/offres/${offreId}`, {
      method: 'POST',
      body: formData,
    }, token);
  },
  getMesCandidatures: (token: string) =>
    request<CandidatureItem[]>('/candidatures/mes-candidatures', {}, token),
  retirerCandidature: (id: number, token: string) =>
    request<CandidatureItem>(`/candidatures/${id}/retirer`, { method: 'PATCH' }, token),
  getCandidaturesOffre: (offreId: number, token: string) =>
    request<CandidatureItem[]>(`/candidatures/offres/${offreId}`, {}, token),
  preselectionnerCandidature: (id: number, token: string) =>
    request<CandidatureItem>(`/candidatures/${id}/preselectionner`, { method: 'PATCH' }, token),
  planifierEntretien: (id: number, dateEntretien: string, noteRecruteur: string, token: string) =>
    request<CandidatureItem>(`/candidatures/${id}/entretien`, {
      method: 'PATCH',
      body: JSON.stringify({ dateEntretien, noteRecruteur }),
    }, token),
  accepterCandidature: (id: number, token: string) =>
    request<CandidatureItem>(`/candidatures/${id}/accepter`, { method: 'PATCH' }, token),
  refuserCandidature: (id: number, token: string) =>
    request<CandidatureItem>(`/candidatures/${id}/refuser`, { method: 'PATCH' }, token),
  openCvPdf: async (candidatureId: number, token: string) => {
    const res = await fetch(`${API_BASE}/candidatures/${candidatureId}/cv`, {
      headers: { Authorization: `Bearer ${token}` },
    });
    if (!res.ok) {
      throw new Error('Impossible de télécharger le CV.');
    }
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    window.open(url, '_blank', 'noopener,noreferrer');
  },
  exportCandidaturesCsv: async (offreId: number, token: string) => {
    const res = await fetch(`${API_BASE}/candidatures/offres/${offreId}/export-csv`, {
      headers: { Authorization: `Bearer ${token}` },
    });
    if (!res.ok) {
      throw new Error('Impossible d’exporter le CSV.');
    }
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `candidatures-offre-${offreId}.csv`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
  },
  getNotifications: (token: string) =>
    request<NotificationItem[]>('/candidatures/notifications', {}, token),
  markNotificationsRead: (token: string) =>
    request<void>('/candidatures/notifications/lire', { method: 'POST' }, token),

  // Salons, Sessions & Assistant LLM
  getSalons: (token?: string) => request<SalonItem[]>('/salons', {}, token),
  createSalon: (payload: { nom: string; theme: string; visibilite: VisibiliteSalon }, token: string) =>
    request<SalonItem>('/salons', { method: 'POST', body: JSON.stringify(payload) }, token),
  rejoindreSalon: (salonId: number, token: string) =>
    request<AdhesionItem>(`/salons/${salonId}/rejoindre`, { method: 'POST' }, token),
  getAdhesionsEnAttente: (salonId: number, token: string) =>
    request<AdhesionItem[]>(`/salons/${salonId}/adhesions-en-attente`, {}, token),
  approuverAdhesion: (salonId: number, membreId: number, token: string) =>
    request<AdhesionItem>(`/salons/${salonId}/adhesions/${membreId}/approuver`, { method: 'PATCH' }, token),
  refuserAdhesion: (salonId: number, membreId: number, token: string) =>
    request<AdhesionItem>(`/salons/${salonId}/adhesions/${membreId}/refuser`, { method: 'PATCH' }, token),
  getSessionActive: (salonId: number, token: string) =>
    request<SessionChatItem>(`/salons/${salonId}/session-active`, {}, token),
  getSessions: (salonId: number, token: string) =>
    request<SessionChatItem[]>(`/salons/${salonId}/sessions`, {}, token),
  nouvelleSession: (salonId: number, token: string) =>
    request<SessionChatItem>(`/salons/${salonId}/sessions/nouvelle`, { method: 'POST' }, token),
  getMessages: (sessionId: number, token: string) =>
    request<MessageItem[]>(`/salons/sessions/${sessionId}/messages`, {}, token),
  sendMessage: (sessionId: number, contenu: string, token: string) =>
    request<MessageItem>(`/salons/sessions/${sessionId}/messages`, {
      method: 'POST',
      body: JSON.stringify({ contenu }),
    }, token),
  askAssistant: (sessionId: number, action: string, prompt: string, token: string) =>
    request<AssistantResponse>(`/salons/sessions/${sessionId}/assistant`, {
      method: 'POST',
      body: JSON.stringify({ action, prompt }),
    }, token),
  signalerSalon: (salonId: number, token: string) =>
    request<void>(`/salons/${salonId}/signaler`, { method: 'POST' }, token),

  // Modération ADMIN
  getSignalements: (token: string) =>
    request<ModerationQueue>('/moderation/signalements', {}, token),
  modererPost: (id: number, action: string, token: string) =>
    request<void>(`/moderation/posts/${id}?action=${action}`, { method: 'PATCH' }, token),
  modererCommentaire: (id: number, action: string, token: string) =>
    request<void>(`/moderation/commentaires/${id}?action=${action}`, { method: 'PATCH' }, token),
  modererSalon: (id: number, action: string, token: string) =>
    request<void>(`/moderation/salons/${id}?action=${action}`, { method: 'PATCH' }, token),

  // Événements IT
  getEvenements: (type?: TypeEvenement | '', token?: string) =>
    request<EvenementItem[]>(type ? `/evenements?type=${type}` : '/evenements', {}, token),
  createEvenement: (
    payload: {
      titre: string;
      contenu: string;
      typeEvenement: TypeEvenement;
      dateEvenement: string;
      lieu: string;
      lienVisio?: string;
      capaciteMax?: number | null;
    },
    token: string
  ) => request<EvenementItem>('/evenements', { method: 'POST', body: JSON.stringify(payload) }, token),
  participerEvenement: (id: number, token: string) =>
    request<EvenementItem>(`/evenements/${id}/participer`, { method: 'POST' }, token),
  annulerParticipation: (id: number, token: string) =>
    request<EvenementItem>(`/evenements/${id}/participer`, { method: 'DELETE' }, token),
};
