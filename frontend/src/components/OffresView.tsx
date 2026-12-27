import React, { useEffect, useMemo, useState } from 'react';
import {
  Briefcase,
  Calendar,
  CalendarClock,
  CheckCircle2,
  Clock,
  Download,
  ExternalLink,
  FileText,
  Github,
  Linkedin,
  MapPin,
  PlusCircle,
  Search,
  Sparkles,
  Upload,
  Users,
  XCircle,
} from 'lucide-react';
import { api } from '../api';
import {
  AuthUser,
  CandidatureItem,
  MatchAnalysis,
  OffreItem,
  StatutCandidature,
  TalentProfile,
  TypeOffre,
} from '../types';
import { Avatar, relativeTime } from './ui';

interface Props {
  user: AuthUser | null;
  searchQuery: string;
  onRequireAuth: () => void;
}

const PIPELINE_STEPS: { key: StatutCandidature; label: string }[] = [
  { key: 'EN_ATTENTE', label: 'Envoyée' },
  { key: 'EN_COURS_EXAMEN', label: 'En examen' },
  { key: 'PRESELECTIONNEE', label: 'Présélectionnée' },
  { key: 'ENTRETIEN', label: 'Entretien' },
];

export const OffresView: React.FC<Props> = ({ user, searchQuery, onRequireAuth }) => {
  const [subTab, setSubTab] = useState<'offres' | 'talents'>('offres');
  const [offres, setOffres] = useState<OffreItem[]>([]);
  const [mesOffres, setMesOffres] = useState<OffreItem[]>([]);
  const [mesCandidatures, setMesCandidatures] = useState<CandidatureItem[]>([]);
  const [matchingByOffre, setMatchingByOffre] = useState<Record<number, MatchAnalysis>>({});
  const [loadingMatchId, setLoadingMatchId] = useState<number | null>(null);

  const [filtreType, setFiltreType] = useState<TypeOffre | ''>('');
  const [onlyOpen, setOnlyOpen] = useState(false);

  // Recruteur : candidatures & filtre compétences & planification entretien
  const [selectedOffreCandidatures, setSelectedOffreCandidatures] = useState<{
    offre: OffreItem;
    list: CandidatureItem[];
  } | null>(null);
  const [candSkillFilter, setCandSkillFilter] = useState('');
  const [interviewTarget, setInterviewTarget] = useState<CandidatureItem | null>(null);
  const [interviewDate, setInterviewDate] = useState('');
  const [interviewNote, setInterviewNote] = useState('');

  // Recruteur : recherche de talents IT
  const [talentQuery, setTalentQuery] = useState('');
  const [talents, setTalents] = useState<TalentProfile[]>([]);

  // Formulaire création offre (RESP_ENTREPRISE)
  const [showCreate, setShowCreate] = useState(false);
  const [titre, setTitre] = useState('');
  const [contenu, setContenu] = useState('');
  const [type, setType] = useState<TypeOffre>('STAGE');
  const [dateLimite, setDateLimite] = useState('');
  const [localisation, setLocalisation] = useState('');
  const [duree, setDuree] = useState('');
  const [competencesRequises, setCompetencesRequises] = useState('');

  // Formulaire candidature (CANDIDAT)
  const [applyOffre, setApplyOffre] = useState<OffreItem | null>(null);
  const [cvFile, setCvFile] = useState<File | null>(null);
  const [message, setMessage] = useState('');

  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadData = async () => {
    try {
      const list = await api.getOffres(filtreType);
      setOffres(list);
      if (user?.role === 'CANDIDAT') {
        setMesCandidatures(await api.getMesCandidatures(user.token));
        setMesOffres([]);
      } else if (user?.role === 'RESP_ENTREPRISE') {
        setMesCandidatures([]);
        setMesOffres(await api.getMesOffres(user.token));
        setTalents(await api.searchTalents(talentQuery, user.token));
      } else {
        setMesCandidatures([]);
        setMesOffres([]);
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur lors du chargement des offres.');
    }
  };

  useEffect(() => {
    loadData();
  }, [filtreType, user]);

  const filteredOffres = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return offres.filter((o) => {
      if (onlyOpen && !o.ouverte) return false;
      if (q) {
        return `${o.titre} ${o.contenu} ${o.auteurNom} ${o.competencesRequises || ''} ${o.localisation || ''}`
          .toLowerCase()
          .includes(q);
      }
      return true;
    });
  }, [offres, onlyOpen, searchQuery]);

  const filteredCandidaturesRecruteur = useMemo(() => {
    if (!selectedOffreCandidatures) return [];
    const q = candSkillFilter.trim().toLowerCase();
    if (!q) return selectedOffreCandidatures.list;
    return selectedOffreCandidatures.list.filter((c) =>
      `${c.candidatNom} ${c.candidatCompetences || ''} ${c.candidatTitreProfil || ''} ${c.message || ''}`
        .toLowerCase()
        .includes(q)
    );
  }, [selectedOffreCandidatures, candSkillFilter]);

  const handleAnalyzeMatch = async (offreId: number) => {
    if (!user) return onRequireAuth();
    setLoadingMatchId(offreId);
    setError(null);
    try {
      const analysis = await api.getMatching(offreId, user.token);
      setMatchingByOffre((prev) => ({ ...prev, [offreId]: analysis }));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Impossible d’analyser la compatibilité.');
    } finally {
      setLoadingMatchId(null);
    }
  };

  const handleCreateOffre = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user) return onRequireAuth();
    setError(null);
    setFeedback(null);
    try {
      await api.createOffre(
        { titre, contenu, type, dateLimite, localisation, duree, competencesRequises },
        user.token
      );
      setTitre('');
      setContenu('');
      setDateLimite('');
      setLocalisation('');
      setDuree('');
      setCompetencesRequises('');
      setShowCreate(false);
      setFeedback('Offre publiée avec succès.');
      await loadData();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur lors de la publication.');
    }
  };

  const handleApply = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user || !applyOffre) return onRequireAuth();
    if (!cvFile) {
      setError('Veuillez joindre votre CV au format PDF.');
      return;
    }
    setError(null);
    setFeedback(null);
    try {
      await api.postuler(applyOffre.id, cvFile, message, user.token);
      setApplyOffre(null);
      setCvFile(null);
      setMessage('');
      setFeedback('Candidature soumise avec succès (statut : Envoyée).');
      await loadData();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur lors de la candidature.');
    }
  };

  const handleRetirer = async (id: number) => {
    if (!user) return;
    setError(null);
    try {
      await api.retirerCandidature(id, user.token);
      setFeedback('Candidature retirée.');
      await loadData();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Impossible de retirer la candidature.');
    }
  };

  const handleInspectCandidatures = async (offre: OffreItem) => {
    if (!user) return;
    setError(null);
    setCandSkillFilter('');
    try {
      const list = await api.getCandidaturesOffre(offre.id, user.token);
      setSelectedOffreCandidatures({ offre, list });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur de consultation.');
    }
  };

  const refreshSelectedCandidatures = async () => {
    if (!user || !selectedOffreCandidatures) return;
    const list = await api.getCandidaturesOffre(selectedOffreCandidatures.offre.id, user.token);
    setSelectedOffreCandidatures({ ...selectedOffreCandidatures, list });
  };

  const handlePreselectionner = async (candId: number) => {
    if (!user) return;
    try {
      await api.preselectionnerCandidature(candId, user.token);
      await refreshSelectedCandidatures();
      setFeedback('Candidat présélectionné et notifié.');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur lors de la présélection.');
    }
  };

  const handlePlanifierEntretien = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user || !interviewTarget) return;
    try {
      const isoDate = interviewDate.length === 16 ? `${interviewDate}:00` : interviewDate;
      await api.planifierEntretien(interviewTarget.id, isoDate, interviewNote, user.token);
      setInterviewTarget(null);
      setInterviewDate('');
      setInterviewNote('');
      await refreshSelectedCandidatures();
      setFeedback('Entretien planifié et notification envoyée au candidat.');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur lors de la planification.');
    }
  };

  const handleDecision = async (candId: number, accepter: boolean) => {
    if (!user) return;
    try {
      if (accepter) {
        await api.accepterCandidature(candId, user.token);
      } else {
        await api.refuserCandidature(candId, user.token);
      }
      await refreshSelectedCandidatures();
      setFeedback(accepter ? 'Candidature acceptée.' : 'Candidature refusée.');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur lors du traitement.');
    }
  };

  const handleViewCv = async (candId: number) => {
    if (!user) return;
    try {
      await api.openCvPdf(candId, user.token);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Impossible d’ouvrir le CV.');
    }
  };

  const handleSearchTalents = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user) return;
    try {
      setTalents(await api.searchTalents(talentQuery, user.token));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Erreur recherche talents.');
    }
  };

  const badgeStatut = (statut: string) => {
    const map: Record<string, string> = {
      EN_ATTENTE: 'bg-amber-100 text-amber-800 dark:bg-amber-500/20 dark:text-amber-300',
      EN_COURS_EXAMEN: 'bg-blue-100 text-blue-800 dark:bg-blue-500/20 dark:text-blue-300',
      PRESELECTIONNEE: 'bg-indigo-100 text-indigo-800 dark:bg-indigo-500/20 dark:text-indigo-300',
      ENTRETIEN: 'bg-purple-100 text-purple-800 dark:bg-purple-500/20 dark:text-purple-300',
      ACCEPTEE: 'bg-emerald-100 text-emerald-800 dark:bg-emerald-500/20 dark:text-emerald-300',
      REFUSEE: 'bg-rose-100 text-rose-800 dark:bg-rose-500/20 dark:text-rose-300',
      RETIREE: 'bg-slate-200 text-slate-700 dark:bg-slate-800 dark:text-slate-400',
    };
    return map[statut] || 'bg-slate-100 text-slate-700';
  };

  const stepIndex = (statut: StatutCandidature): number => {
    switch (statut) {
      case 'EN_ATTENTE':
        return 0;
      case 'EN_COURS_EXAMEN':
        return 1;
      case 'PRESELECTIONNEE':
        return 2;
      case 'ENTRETIEN':
        return 3;
      case 'ACCEPTEE':
      case 'REFUSEE':
        return 4;
      default:
        return -1;
    }
  };

  const totalCandidaturesRecruteur = mesOffres.reduce((acc, o) => acc + o.nombreCandidatures, 0);
  const offresOuvertesRecruteur = mesOffres.filter((o) => o.ouverte).length;

  return (
    <div className="mx-auto max-w-6xl space-y-6">
      {/* Header + Contrôles */}
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div>
          <h2 className="flex items-center gap-2 text-lg font-extrabold text-slate-900 dark:text-white">
            <Briefcase className="h-5 w-5 text-emerald-500" />
            {user?.role === 'RESP_ENTREPRISE'
              ? 'Espace Recruteur — Offres, Candidats & Talents'
              : 'Offres IT, Matching IA & Candidatures'}
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            {user?.role === 'RESP_ENTREPRISE'
              ? 'Pilotez vos offres, filtrez les candidats par compétences et planifiez vos entretiens'
              : 'Analysez votre compatibilité IA avant de postuler et suivez chaque étape de votre candidature'}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {user?.role === 'RESP_ENTREPRISE' && (
            <div className="flex gap-1 rounded-xl bg-slate-100 p-1 text-xs font-semibold dark:bg-slate-950">
              <button
                onClick={() => setSubTab('offres')}
                className={`rounded-lg px-3 py-1.5 transition ${
                  subTab === 'offres'
                    ? 'bg-white text-emsi-600 shadow-sm dark:bg-slate-800 dark:text-white'
                    : 'text-slate-600 dark:text-slate-400'
                }`}
              >
                Offres & Candidatures
              </button>
              <button
                onClick={() => setSubTab('talents')}
                className={`inline-flex items-center gap-1 rounded-lg px-3 py-1.5 transition ${
                  subTab === 'talents'
                    ? 'bg-white text-emsi-600 shadow-sm dark:bg-slate-800 dark:text-white'
                    : 'text-slate-600 dark:text-slate-400'
                }`}
              >
                <Users className="h-3.5 w-3.5" /> Talents IT
              </button>
            </div>
          )}

          {subTab === 'offres' && (
            <>
              <div className="flex flex-wrap gap-1 rounded-xl bg-slate-100 p-1 text-xs font-semibold dark:bg-slate-950">
                {(['', 'EMPLOI', 'STAGE', 'COLLABORATION'] as const).map((t) => (
                  <button
                    key={t || 'ALL'}
                    onClick={() => setFiltreType(t)}
                    className={`rounded-lg px-3 py-1.5 transition ${
                      filtreType === t
                        ? 'bg-white text-emsi-600 shadow-sm dark:bg-slate-800 dark:text-white'
                        : 'text-slate-600 hover:text-slate-900 dark:text-slate-400'
                    }`}
                  >
                    {t || 'Toutes'}
                  </button>
                ))}
              </div>

              <button
                onClick={() => setOnlyOpen(!onlyOpen)}
                className={`rounded-xl border px-3 py-2 text-xs font-semibold transition ${
                  onlyOpen
                    ? 'border-emerald-500 bg-emerald-50 text-emerald-700 dark:bg-emerald-500/15 dark:text-emerald-300'
                    : 'border-slate-200 text-slate-600 hover:bg-slate-50 dark:border-slate-800 dark:text-slate-400'
                }`}
              >
                Ouvertes
              </button>

              {user?.role === 'RESP_ENTREPRISE' && (
                <button
                  onClick={() => setShowCreate(!showCreate)}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-emsi-600 to-indigo-600 px-4 py-2 text-xs font-semibold text-white shadow-sm hover:brightness-110"
                >
                  <PlusCircle className="h-4 w-4" />
                  Nouvelle offre
                </button>
              )}
            </>
          )}
        </div>
      </div>

      {/* Dashboard KPI Recruteur */}
      {user?.role === 'RESP_ENTREPRISE' && subTab === 'offres' && (
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
          <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <p className="font-mono text-2xl font-extrabold text-slate-900 dark:text-white">{mesOffres.length}</p>
            <p className="text-xs text-slate-500">Mes offres publiées</p>
          </div>
          <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <p className="font-mono text-2xl font-extrabold text-emerald-600">{offresOuvertesRecruteur}</p>
            <p className="text-xs text-slate-500">Offres ouvertes</p>
          </div>
          <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <p className="font-mono text-2xl font-extrabold text-emsi-600">{totalCandidaturesRecruteur}</p>
            <p className="text-xs text-slate-500">Candidatures reçues</p>
          </div>
          <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <p className="font-mono text-2xl font-extrabold text-indigo-600">{talents.length}</p>
            <p className="text-xs text-slate-500">Talents IT disponibles</p>
          </div>
        </div>
      )}

      {feedback && (
        <div className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-xs text-emerald-800 dark:border-emerald-500/30 dark:bg-emerald-500/10 dark:text-emerald-300">
          {feedback}
        </div>
      )}
      {error && (
        <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-xs text-red-800 dark:border-red-500/30 dark:bg-red-500/10 dark:text-red-300">
          {error}
        </div>
      )}

      {/* Vue Recherche de Talents IT (Recruteur) */}
      {user?.role === 'RESP_ENTREPRISE' && subTab === 'talents' && (
        <div className="space-y-4">
          <form onSubmit={handleSearchTalents} className="flex gap-2 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <input
                value={talentQuery}
                onChange={(e) => setTalentQuery(e.target.value)}
                placeholder="Rechercher des profils par technologie (ex: Java, Spring Boot, React, Docker...)"
                className="w-full rounded-xl border border-slate-200 bg-slate-50 py-2 pl-9 pr-3 text-sm text-slate-900 focus:border-emsi-600 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-white"
              />
            </div>
            <button
              type="submit"
              className="rounded-xl bg-emsi-600 px-4 py-2 text-xs font-semibold text-white hover:bg-emsi-700"
            >
              Rechercher
            </button>
          </form>

          {talents.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center text-sm text-slate-500 dark:border-slate-700 dark:bg-slate-900">
              Aucun profil candidat ne correspond à « {talentQuery} ».
            </div>
          ) : (
            <div className="grid gap-4 md:grid-cols-2">
              {talents.map((t) => (
                <div
                  key={t.id}
                  className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900"
                >
                  <div className="flex items-start gap-3">
                    <Avatar name={t.nom} role="CANDIDAT" size="lg" />
                    <div className="flex-1">
                      <h3 className="text-base font-bold text-slate-900 dark:text-white">{t.nom}</h3>
                      <p className="text-xs font-medium text-emsi-600 dark:text-cyan-400">
                        {t.titreProfil || 'Développeur IT'}
                      </p>
                      {t.bio && <p className="mt-1.5 text-xs text-slate-600 dark:text-slate-400">{t.bio}</p>}
                    </div>
                  </div>

                  {t.competences && (
                    <div className="mt-3 flex flex-wrap gap-1.5">
                      {t.competences.split(',').map((s) => s.trim()).filter(Boolean).map((skill) => (
                        <span
                          key={skill}
                          className="rounded-md bg-slate-100 px-2 py-0.5 font-mono text-[10px] font-semibold text-slate-700 dark:bg-slate-800 dark:text-slate-300"
                        >
                          {skill}
                        </span>
                      ))}
                    </div>
                  )}

                  {t.projets && (
                    <p className="mt-3 rounded-xl bg-slate-50 p-2.5 text-xs text-slate-700 dark:bg-slate-950/60 dark:text-slate-300">
                      <strong>Projets :</strong> {t.projets}
                    </p>
                  )}

                  {(t.githubUrl || t.linkedinUrl) && (
                    <div className="mt-3 flex gap-2">
                      {t.githubUrl && (
                        <a
                          href={t.githubUrl}
                          target="_blank"
                          rel="noreferrer"
                          className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300"
                        >
                          <Github className="h-3.5 w-3.5" /> GitHub
                        </a>
                      )}
                      {t.linkedinUrl && (
                        <a
                          href={t.linkedinUrl}
                          target="_blank"
                          rel="noreferrer"
                          className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300"
                        >
                          <Linkedin className="h-3.5 w-3.5 text-blue-600" /> LinkedIn
                        </a>
                      )}
                    </div>
                  )}
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* Vue Offres & Candidatures */}
      {subTab === 'offres' && (
        <>
          {showCreate && user?.role === 'RESP_ENTREPRISE' && (
            <form
              onSubmit={handleCreateOffre}
              className="space-y-3 rounded-2xl border border-emsi-200 bg-white p-5 shadow-sm dark:border-emsi-500/30 dark:bg-slate-900"
            >
              <h3 className="text-sm font-bold text-slate-900 dark:text-white">Publier une nouvelle offre IT</h3>
              <div className="grid gap-3 md:grid-cols-3">
                <input
                  required
                  value={titre}
                  onChange={(e) => setTitre(e.target.value)}
                  placeholder="Titre (ex: Développeur Java / React)"
                  className="rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-sm md:col-span-2 dark:border-slate-700 dark:bg-slate-950 dark:text-white"
                />
                <select
                  value={type}
                  onChange={(e) => setType(e.target.value as TypeOffre)}
                  className="rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-sm dark:border-slate-700 dark:bg-slate-950 dark:text-white"
                >
                  <option value="STAGE">Stage</option>
                  <option value="EMPLOI">Emploi</option>
                  <option value="COLLABORATION">Collaboration</option>
                </select>
              </div>
              <div className="grid gap-3 md:grid-cols-3">
                <input
                  value={localisation}
                  onChange={(e) => setLocalisation(e.target.value)}
                  placeholder="Localisation (ex: Casablanca / Hybride)"
                  className="rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-xs dark:border-slate-700 dark:bg-slate-950 dark:text-white"
                />
                <input
                  value={duree}
                  onChange={(e) => setDuree(e.target.value)}
                  placeholder="Durée / Contrat (ex: 6 mois, CDI)"
                  className="rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-xs dark:border-slate-700 dark:bg-slate-950 dark:text-white"
                />
                <input
                  value={competencesRequises}
                  onChange={(e) => setCompetencesRequises(e.target.value)}
                  placeholder="Compétences (Java, React, Docker...)"
                  className="rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 font-mono text-xs dark:border-slate-700 dark:bg-slate-950 dark:text-white"
                />
              </div>
              <textarea
                required
                rows={3}
                value={contenu}
                onChange={(e) => setContenu(e.target.value)}
                placeholder="Description des missions, contexte technique et avantages..."
                className="w-full rounded-xl border border-slate-300 bg-slate-50 p-3 text-sm dark:border-slate-700 dark:bg-slate-950 dark:text-white"
              />
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="flex items-center gap-2 text-xs">
                  <label className="font-semibold text-slate-600 dark:text-slate-300">Date limite :</label>
                  <input
                    type="date"
                    required
                    value={dateLimite}
                    onChange={(e) => setDateLimite(e.target.value)}
                    className="rounded-xl border border-slate-300 bg-slate-50 px-3 py-1.5 text-xs dark:border-slate-700 dark:bg-slate-950 dark:text-white"
                  />
                </div>
                <button
                  type="submit"
                  className="rounded-xl bg-emsi-600 px-4 py-2 text-xs font-semibold text-white hover:bg-emsi-700"
                >
                  Publier l'offre
                </button>
              </div>
            </form>
          )}

          {/* Liste des offres */}
          <div className="grid gap-4 md:grid-cols-2">
            {filteredOffres.map((offre) => {
              const match = matchingByOffre[offre.id];
              const requiredSkills = (offre.competencesRequises || '')
                .split(',')
                .map((s) => s.trim())
                .filter(Boolean);

              return (
                <div
                  key={offre.id}
                  className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:border-slate-300 dark:border-slate-800 dark:bg-slate-900 dark:hover:border-slate-700"
                >
                  <div>
                    <div className="mb-3 flex items-center justify-between">
                      <span className="rounded-md bg-emsi-50 px-2.5 py-0.5 font-mono text-[11px] font-semibold text-emsi-700 dark:bg-emsi-500/15 dark:text-blue-300">
                        {offre.type}
                      </span>
                      <span
                        className={`rounded-full px-2.5 py-0.5 font-mono text-[10px] font-semibold ${
                          offre.ouverte
                            ? 'bg-emerald-100 text-emerald-800 dark:bg-emerald-500/20 dark:text-emerald-300'
                            : 'bg-slate-200 text-slate-600 dark:bg-slate-800 dark:text-slate-400'
                        }`}
                      >
                        {offre.ouverte ? 'OUVERTE' : 'CLÔTURÉE'}
                      </span>
                    </div>

                    <div className="flex items-start gap-3">
                      <Avatar name={offre.auteurNom} role="RESP_ENTREPRISE" />
                      <div>
                        <h3 className="text-base font-bold text-slate-900 dark:text-white">{offre.titre}</h3>
                        <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
                          {offre.auteurNom} • {relativeTime(offre.datePublication)}
                        </p>
                      </div>
                    </div>

                    {/* Métadonnées enrichies */}
                    <div className="mt-3 flex flex-wrap gap-3 text-xs text-slate-600 dark:text-slate-400">
                      {offre.localisation && (
                        <span className="inline-flex items-center gap-1">
                          <MapPin className="h-3.5 w-3.5 text-emsi-500" /> {offre.localisation}
                        </span>
                      )}
                      {offre.duree && (
                        <span className="inline-flex items-center gap-1">
                          <Clock className="h-3.5 w-3.5 text-indigo-500" /> {offre.duree}
                        </span>
                      )}
                      <span className="inline-flex items-center gap-1">
                        <Calendar className="h-3.5 w-3.5 text-emerald-500" /> Limite : {offre.dateLimite}
                      </span>
                    </div>

                    <p className="mt-3 text-sm leading-relaxed text-slate-700 dark:text-slate-300">{offre.contenu}</p>

                    {requiredSkills.length > 0 && (
                      <div className="mt-3 flex flex-wrap gap-1.5">
                        {requiredSkills.map((skill) => (
                          <span
                            key={skill}
                            className="rounded-md border border-slate-200 bg-slate-50 px-2 py-0.5 font-mono text-[10px] font-medium text-slate-700 dark:border-slate-700 dark:bg-slate-950 dark:text-slate-300"
                          >
                            {skill}
                          </span>
                        ))}
                      </div>
                    )}

                    {/* Panneau résultat Matching IA */}
                    {match && (
                      <div className="mt-4 space-y-2 rounded-xl border border-indigo-200 bg-indigo-50/70 p-3.5 text-xs dark:border-indigo-500/30 dark:bg-indigo-500/10">
                        <div className="flex items-center justify-between">
                          <span className="inline-flex items-center gap-1 font-bold text-indigo-800 dark:text-cyan-300">
                            <Sparkles className="h-3.5 w-3.5" /> Score de compatibilité IA
                          </span>
                          <span className="rounded-full bg-indigo-600 px-2.5 py-0.5 font-mono font-bold text-white">
                            {match.score}%
                          </span>
                        </div>
                        <div className="h-2 w-full overflow-hidden rounded-full bg-indigo-200 dark:bg-slate-800">
                          <div
                            className="h-full rounded-full bg-gradient-to-r from-emsi-600 to-emerald-500"
                            style={{ width: `${match.score}%` }}
                          />
                        </div>
                        {match.competencesCorrespondantes.length > 0 && (
                          <p className="text-emerald-700 dark:text-emerald-300">
                            <strong>Acquises :</strong> {match.competencesCorrespondantes.join(', ')}
                          </p>
                        )}
                        {match.competencesManquantes.length > 0 && (
                          <p className="text-amber-700 dark:text-amber-300">
                            <strong>À renforcer :</strong> {match.competencesManquantes.join(', ')}
                          </p>
                        )}
                        <p className="text-slate-700 dark:text-slate-300">{match.conseilIA}</p>
                      </div>
                    )}
                  </div>

                  <div className="mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-3 dark:border-slate-800">
                    <span className="font-mono text-xs text-slate-500 dark:text-slate-400">
                      {offre.nombreCandidatures} candidature{offre.nombreCandidatures > 1 ? 's' : ''}
                    </span>

                    <div className="flex flex-wrap gap-2">
                      {user?.role === 'CANDIDAT' && (
                        <button
                          onClick={() => handleAnalyzeMatch(offre.id)}
                          disabled={loadingMatchId === offre.id}
                          className="inline-flex items-center gap-1 rounded-xl border border-indigo-200 bg-indigo-50 px-3 py-1.5 text-xs font-semibold text-indigo-700 hover:bg-indigo-100 dark:border-indigo-500/30 dark:bg-indigo-500/15 dark:text-cyan-300"
                        >
                          <Sparkles className="h-3.5 w-3.5" />
                          {loadingMatchId === offre.id ? 'Analyse...' : 'Matching IA'}
                        </button>
                      )}

                      {(!user || user.role === 'CANDIDAT') && (
                        <button
                          disabled={!offre.ouverte}
                          onClick={() => (user ? setApplyOffre(offre) : onRequireAuth())}
                          className="rounded-xl bg-emsi-600 px-3.5 py-1.5 text-xs font-semibold text-white transition hover:bg-emsi-700 disabled:cursor-not-allowed disabled:bg-slate-300 dark:disabled:bg-slate-800"
                        >
                          Postuler avec CV
                        </button>
                      )}

                      {user?.role === 'RESP_ENTREPRISE' && user.userId === offre.auteurId && (
                        <button
                          onClick={() => handleInspectCandidatures(offre)}
                          className="rounded-xl bg-slate-900 px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-slate-800 dark:bg-emsi-600 dark:hover:bg-emsi-700"
                        >
                          Gérer les candidatures ({offre.nombreCandidatures})
                        </button>
                      )}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>

          {/* Suivi visuel des candidatures côté Candidat (5 étapes) */}
          {user?.role === 'CANDIDAT' && mesCandidatures.length > 0 && (
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
              <h3 className="mb-4 flex items-center gap-2 text-sm font-bold text-slate-900 dark:text-white">
                <FileText className="h-4 w-4 text-emsi-600" />
                Tableau de suivi de mes candidatures ({mesCandidatures.length})
              </h3>
              <div className="space-y-3">
                {mesCandidatures.map((c) => {
                  const idx = stepIndex(c.statut);
                  const isFinal = c.statut === 'ACCEPTEE' || c.statut === 'REFUSEE' || c.statut === 'RETIREE';
                  return (
                    <div
                      key={c.id}
                      className="rounded-xl border border-slate-100 bg-slate-50 p-4 dark:border-slate-800 dark:bg-slate-950/60"
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div>
                          <p className="text-sm font-bold text-slate-900 dark:text-white">{c.offreTitre}</p>
                          <p className="text-xs text-slate-500 dark:text-slate-400">
                            Déposée {relativeTime(c.dateEnvoi)}
                          </p>
                          {c.dateEntretien && (
                            <p className="mt-1 inline-flex items-center gap-1 rounded-md bg-purple-100 px-2 py-0.5 text-[11px] font-semibold text-purple-800 dark:bg-purple-500/20 dark:text-purple-300">
                              <CalendarClock className="h-3.5 w-3.5" />
                              Entretien le {new Date(c.dateEntretien).toLocaleString('fr-FR')}
                              {c.noteRecruteur ? ` — ${c.noteRecruteur}` : ''}
                            </p>
                          )}
                        </div>
                        <div className="flex items-center gap-2">
                          <button
                            onClick={() => handleViewCv(c.id)}
                            className="inline-flex items-center gap-1 rounded-lg border border-slate-200 bg-white px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-300"
                          >
                            <ExternalLink className="h-3 w-3" /> CV PDF
                          </button>
                          <span className={`rounded-full px-2.5 py-0.5 font-mono text-[11px] font-semibold ${badgeStatut(c.statut)}`}>
                            {c.statut}
                          </span>
                          {c.statut === 'EN_ATTENTE' && (
                            <button
                              onClick={() => handleRetirer(c.id)}
                              className="rounded-lg border border-rose-200 px-2.5 py-1 text-xs font-semibold text-rose-700 hover:bg-rose-50 dark:border-rose-500/30 dark:text-rose-300"
                            >
                              Retirer
                            </button>
                          )}
                        </div>
                      </div>

                      {/* Pipeline visuel 5 étapes */}
                      <div className="mt-3 flex flex-wrap items-center gap-1.5 text-[11px]">
                        {PIPELINE_STEPS.map((step, i) => {
                          const reached = idx >= i;
                          return (
                            <React.Fragment key={step.key}>
                              <span
                                className={`rounded-md px-2.5 py-1 font-medium ${
                                  reached
                                    ? 'bg-emsi-100 text-emsi-800 dark:bg-emsi-500/25 dark:text-blue-200'
                                    : 'bg-slate-200/70 text-slate-400 dark:bg-slate-800'
                                }`}
                              >
                                {step.label}
                              </span>
                              <span className="text-slate-300 dark:text-slate-700">→</span>
                            </React.Fragment>
                          );
                        })}
                        <span
                          className={`rounded-md px-2.5 py-1 font-semibold ${
                            isFinal ? badgeStatut(c.statut) : 'bg-slate-200/70 text-slate-400 dark:bg-slate-800'
                          }`}
                        >
                          {isFinal ? c.statut : 'Décision finale'}
                        </span>
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>
          )}

          {/* Panneau Recruteur : gestion avancée des candidatures d'une offre */}
          {selectedOffreCandidatures && (
            <div className="rounded-2xl border border-emsi-200 bg-white p-5 shadow-sm dark:border-emsi-500/30 dark:bg-slate-900">
              <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
                <div>
                  <h3 className="text-sm font-bold text-slate-900 dark:text-white">
                    Candidatures reçues — {selectedOffreCandidatures.offre.titre}
                  </h3>
                  <p className="text-xs text-slate-500">
                    Filtrez par compétence, consultez les CV PDF et faites avancer les candidats dans le pipeline.
                  </p>
                </div>
                <div className="flex items-center gap-2">
                  <input
                    value={candSkillFilter}
                    onChange={(e) => setCandSkillFilter(e.target.value)}
                    placeholder="Filtrer par compétence (ex: Java)..."
                    className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs dark:border-slate-700 dark:bg-slate-950 dark:text-white"
                  />
                  <button
                    onClick={() => user && api.exportCandidaturesCsv(selectedOffreCandidatures.offre.id, user.token).catch((e) => setError(e instanceof Error ? e.message : 'Erreur export CSV.'))}
                    className="inline-flex items-center gap-1 rounded-xl border border-emerald-300 bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-700 hover:bg-emerald-100 dark:border-emerald-500/30 dark:bg-emerald-500/15 dark:text-emerald-300"
                  >
                    <Download className="h-3.5 w-3.5" /> Export CSV
                  </button>
                  <button
                    onClick={() => setSelectedOffreCandidatures(null)}
                    className="text-xs font-semibold text-slate-500 hover:underline"
                  >
                    Fermer
                  </button>
                </div>
              </div>

              {filteredCandidaturesRecruteur.length === 0 ? (
                <p className="text-xs text-slate-500">Aucune candidature correspondante.</p>
              ) : (
                <div className="space-y-3">
                  {filteredCandidaturesRecruteur.map((c) => {
                    const isFinal = c.statut === 'ACCEPTEE' || c.statut === 'REFUSEE' || c.statut === 'RETIREE';
                    return (
                      <div
                        key={c.id}
                        className="rounded-xl border border-slate-100 bg-slate-50 p-4 dark:border-slate-800 dark:bg-slate-950/60"
                      >
                        <div className="flex flex-wrap items-start justify-between gap-3">
                          <div className="flex items-start gap-3">
                            <Avatar name={c.candidatNom} role="CANDIDAT" />
                            <div>
                              <p className="text-sm font-bold text-slate-900 dark:text-white">{c.candidatNom}</p>
                              {c.candidatTitreProfil && (
                                <p className="text-xs font-medium text-emsi-600 dark:text-cyan-400">
                                  {c.candidatTitreProfil}
                                </p>
                              )}
                              <p className="mt-1 text-xs text-slate-600 dark:text-slate-400">
                                {c.message || 'Aucun message'}
                              </p>
                              {c.candidatCompetences && (
                                <div className="mt-2 flex flex-wrap gap-1">
                                  {c.candidatCompetences.split(',').map((s) => s.trim()).filter(Boolean).map((skill) => (
                                    <span
                                      key={skill}
                                      className="rounded bg-white px-2 py-0.5 font-mono text-[10px] text-slate-700 shadow-sm dark:bg-slate-900 dark:text-slate-300"
                                    >
                                      {skill}
                                    </span>
                                  ))}
                                </div>
                              )}
                              {c.dateEntretien && (
                                <p className="mt-2 text-xs font-semibold text-purple-700 dark:text-purple-300">
                                  Entretien prévu le {new Date(c.dateEntretien).toLocaleString('fr-FR')}
                                </p>
                              )}
                            </div>
                          </div>

                          <div className="flex flex-wrap items-center gap-2">
                            {c.candidatGithubUrl && (
                              <a
                                href={c.candidatGithubUrl}
                                target="_blank"
                                rel="noreferrer"
                                className="rounded-lg border border-slate-200 bg-white p-1.5 text-slate-700 hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-300"
                                title="GitHub"
                              >
                                <Github className="h-3.5 w-3.5" />
                              </a>
                            )}
                            {c.candidatLinkedinUrl && (
                              <a
                                href={c.candidatLinkedinUrl}
                                target="_blank"
                                rel="noreferrer"
                                className="rounded-lg border border-slate-200 bg-white p-1.5 text-blue-600 hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-900"
                                title="LinkedIn"
                              >
                                <Linkedin className="h-3.5 w-3.5" />
                              </a>
                            )}
                            <button
                              onClick={() => handleViewCv(c.id)}
                              className="inline-flex items-center gap-1 rounded-lg border border-slate-200 bg-white px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-300"
                            >
                              <ExternalLink className="h-3 w-3" /> CV PDF
                            </button>
                            <span className={`rounded-full px-2.5 py-0.5 font-mono text-[11px] font-semibold ${badgeStatut(c.statut)}`}>
                              {c.statut}
                            </span>
                          </div>
                        </div>

                        {!isFinal && (
                          <div className="mt-3 flex flex-wrap justify-end gap-2 border-t border-slate-200/70 pt-3 dark:border-slate-800">
                            {c.statut !== 'PRESELECTIONNEE' && c.statut !== 'ENTRETIEN' && (
                              <button
                                onClick={() => handlePreselectionner(c.id)}
                                className="rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-indigo-700"
                              >
                                Présélectionner
                              </button>
                            )}
                            <button
                              onClick={() => {
                                setInterviewTarget(c);
                                setInterviewDate('');
                                setInterviewNote('');
                              }}
                              className="inline-flex items-center gap-1 rounded-lg bg-purple-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-purple-700"
                            >
                              <CalendarClock className="h-3.5 w-3.5" /> Planifier entretien
                            </button>
                            <button
                              onClick={() => handleDecision(c.id, true)}
                              className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700"
                            >
                              <CheckCircle2 className="h-3.5 w-3.5" /> Accepter
                            </button>
                            <button
                              onClick={() => handleDecision(c.id, false)}
                              className="inline-flex items-center gap-1 rounded-lg bg-rose-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-rose-700"
                            >
                              <XCircle className="h-3.5 w-3.5" /> Refuser
                            </button>
                          </div>
                        )}
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          )}
        </>
      )}

      {/* Modal dépôt CV pour candidat */}
      {applyOffre && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/65 p-4 backdrop-blur-sm">
          <form
            onSubmit={handleApply}
            className="w-full max-w-md space-y-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl dark:border-slate-800 dark:bg-slate-900"
          >
            <h3 className="text-base font-bold text-slate-900 dark:text-white">
              Postuler à : {applyOffre.titre}
            </h3>
            <div>
              <label className="mb-1.5 block text-xs font-semibold uppercase text-slate-500 dark:text-slate-400">
                Déposer votre CV (PDF valide, max 5 Mo)
              </label>
              <label className="flex cursor-pointer items-center justify-center gap-2 rounded-xl border-2 border-dashed border-slate-300 p-4 text-xs font-medium text-slate-600 transition hover:border-emsi-600 dark:border-slate-700 dark:text-slate-300">
                <Upload className="h-4 w-4 text-emsi-500" />
                <span>{cvFile ? cvFile.name : 'Sélectionner un fichier .pdf'}</span>
                <input
                  type="file"
                  accept="application/pdf,.pdf"
                  className="hidden"
                  onChange={(e) => setCvFile(e.target.files?.[0] || null)}
                />
              </label>
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold uppercase text-slate-500 dark:text-slate-400">
                Message de motivation
              </label>
              <textarea
                rows={3}
                value={message}
                onChange={(e) => setMessage(e.target.value)}
                placeholder="Présentez vos compétences clés et votre disponibilité..."
                className="w-full rounded-xl border border-slate-300 bg-slate-50 p-3 text-sm dark:border-slate-700 dark:bg-slate-950 dark:text-white"
              />
            </div>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setApplyOffre(null)}
                className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold text-slate-700 dark:border-slate-700 dark:text-slate-300"
              >
                Annuler
              </button>
              <button
                type="submit"
                className="rounded-xl bg-emsi-600 px-4 py-2 text-xs font-semibold text-white hover:bg-emsi-700"
              >
                Envoyer ma candidature
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Modal planification entretien (Recruteur) */}
      {interviewTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/65 p-4 backdrop-blur-sm">
          <form
            onSubmit={handlePlanifierEntretien}
            className="w-full max-w-md space-y-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl dark:border-slate-800 dark:bg-slate-900"
          >
            <h3 className="text-base font-bold text-slate-900 dark:text-white">
              Planifier un entretien — {interviewTarget.candidatNom}
            </h3>
            <div>
              <label className="mb-1 block text-xs font-semibold uppercase text-slate-500 dark:text-slate-400">
                Date et heure de l’entretien
              </label>
              <input
                type="datetime-local"
                required
                value={interviewDate}
                onChange={(e) => setInterviewDate(e.target.value)}
                className="w-full rounded-xl border border-slate-300 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950 dark:text-white"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold uppercase text-slate-500 dark:text-slate-400">
                Note / Lien visio ou lieu
              </label>
              <textarea
                rows={2}
                value={interviewNote}
                onChange={(e) => setInterviewNote(e.target.value)}
                placeholder="Ex: Entretien technique Spring Boot & React (Google Meet)"
                className="w-full rounded-xl border border-slate-300 bg-slate-50 p-3 text-sm dark:border-slate-700 dark:bg-slate-950 dark:text-white"
              />
            </div>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setInterviewTarget(null)}
                className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold text-slate-700 dark:border-slate-700 dark:text-slate-300"
              >
                Annuler
              </button>
              <button
                type="submit"
                className="rounded-xl bg-purple-600 px-4 py-2 text-xs font-semibold text-white hover:bg-purple-700"
              >
                Confirmer l’entretien
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
