import React, { useEffect, useState } from 'react';
import { Calendar, FolderGit2, Github, Linkedin, Mail, Save, Sparkles, Upload, X } from 'lucide-react';
import { api } from '../api';
import { AuthUser, UserProfile } from '../types';
import { Avatar, RoleBadge } from './ui';

interface Props {
  user: AuthUser;
  onClose: () => void;
  onUpdated: (newNom: string) => void;
}

export const ProfileModal: React.FC<Props> = ({ user, onClose, onUpdated }) => {
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [nom, setNom] = useState(user.nom);
  const [titreProfil, setTitreProfil] = useState('');
  const [bio, setBio] = useState('');
  const [competences, setCompetences] = useState('');
  const [githubUrl, setGithubUrl] = useState('');
  const [linkedinUrl, setLinkedinUrl] = useState('');
  const [projets, setProjets] = useState('');

  const [saving, setSaving] = useState(false);
  const [extracting, setExtracting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [savedMsg, setSavedMsg] = useState<string | null>(null);

  const handleExtractCv = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setError(null);
    setSavedMsg(null);
    setExtracting(true);
    try {
      const res = await api.extractSkillsFromCv(file, user.token);
      if (res.competences.length === 0) {
        setSavedMsg('Aucune nouvelle compétence technique détectée dans ce PDF.');
      } else {
        const existing = competences.split(',').map((s) => s.trim()).filter(Boolean);
        const merged = Array.from(new Set([...existing, ...res.competences]));
        setCompetences(merged.join(', '));
        setSavedMsg(`${res.competences.length} compétence(s) extraite(s) depuis votre CV PDF !`);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Erreur lecture PDF.');
    } finally {
      setExtracting(false);
      e.target.value = '';
    }
  };

  useEffect(() => {
    api.getProfile(user.token)
      .then((p) => {
        setProfile(p);
        setNom(p.nom);
        setTitreProfil(p.titreProfil ?? '');
        setBio(p.bio ?? '');
        setCompetences(p.competences ?? '');
        setGithubUrl(p.githubUrl ?? '');
        setLinkedinUrl(p.linkedinUrl ?? '');
        setProjets(p.projets ?? '');
      })
      .catch((e) => setError(e instanceof Error ? e.message : 'Impossible de charger le profil.'));
  }, [user.token]);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSavedMsg(null);
    setSaving(true);
    try {
      const updated = await api.updateProfile(
        { nom, titreProfil, bio, competences, githubUrl, linkedinUrl, projets },
        user.token
      );
      setProfile(updated);
      onUpdated(updated.nom);
      setSavedMsg('Profil développeur enregistré (matching IA mis à jour).');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Erreur lors de la mise à jour.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-sm">
      <div className="max-h-[92vh] w-full max-w-2xl overflow-y-auto rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl dark:border-slate-800 dark:bg-slate-900">
        <div className="mb-5 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <Avatar name={nom || user.nom} role={user.role} size="lg" />
            <div>
              <h2 className="text-lg font-bold text-slate-900 dark:text-white">Profil professionnel & Portfolio</h2>
              <div className="mt-1 flex items-center gap-2">
                <RoleBadge role={user.role} />
                <span className="flex items-center gap-1 font-mono text-[11px] text-slate-500">
                  <Mail className="h-3 w-3" /> {profile?.email ?? user.email}
                </span>
              </div>
            </div>
          </div>
          <button
            onClick={onClose}
            className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-600 dark:hover:bg-slate-800"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {error && (
          <div className="mb-3 rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700 dark:border-red-500/30 dark:bg-red-500/10 dark:text-red-300">
            {error}
          </div>
        )}
        {savedMsg && (
          <div className="mb-3 rounded-xl border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs text-emerald-700 dark:border-emerald-500/30 dark:bg-emerald-500/10 dark:text-emerald-300">
            {savedMsg}
          </div>
        )}

        <form onSubmit={handleSave} className="space-y-4">
          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
                Nom complet
              </label>
              <input
                required
                value={nom}
                onChange={(e) => setNom(e.target.value)}
                className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm text-slate-900 focus:border-emsi-600 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-white"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
                Titre / Spécialité
              </label>
              <input
                value={titreProfil}
                onChange={(e) => setTitreProfil(e.target.value)}
                placeholder="Ex: Ingénieur Full-Stack Java / React"
                className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm text-slate-900 focus:border-emsi-600 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-white"
              />
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
              Bio technique
            </label>
            <textarea
              rows={2}
              value={bio}
              onChange={(e) => setBio(e.target.value)}
              placeholder="Résumez votre parcours, vos objectifs et vos centres d'intérêt IT..."
              className="w-full rounded-xl border border-slate-300 bg-white p-3 text-sm text-slate-900 focus:border-emsi-600 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-white"
            />
          </div>

          <div>
            <div className="mb-1 flex flex-wrap items-center justify-between gap-2">
              <label className="block text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
                Compétences & Technologies maîtrisées (séparées par des virgules)
              </label>
              <label className="inline-flex cursor-pointer items-center gap-1 rounded-lg border border-indigo-200 bg-indigo-50 px-2.5 py-1 text-[11px] font-semibold text-indigo-700 hover:bg-indigo-100 dark:border-indigo-500/30 dark:bg-indigo-500/15 dark:text-cyan-300">
                {extracting ? <Sparkles className="h-3 w-3 animate-pulse" /> : <Upload className="h-3 w-3" />}
                <span>{extracting ? 'Analyse PDF...' : 'Importer depuis CV PDF'}</span>
                <input
                  type="file"
                  accept="application/pdf,.pdf"
                  className="hidden"
                  onChange={handleExtractCv}
                />
              </label>
            </div>
            <input
              value={competences}
              onChange={(e) => setCompetences(e.target.value)}
              placeholder="Ex: Java, Spring Boot, React, TypeScript, Docker, PostgreSQL"
              className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 font-mono text-xs text-slate-900 focus:border-emsi-600 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-white"
            />
          </div>

          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 flex items-center gap-1 text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
                <Github className="h-3.5 w-3.5" /> GitHub
              </label>
              <input
                value={githubUrl}
                onChange={(e) => setGithubUrl(e.target.value)}
                placeholder="https://github.com/..."
                className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-xs text-slate-900 focus:border-emsi-600 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-white"
              />
            </div>
            <div>
              <label className="mb-1 flex items-center gap-1 text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
                <Linkedin className="h-3.5 w-3.5" /> LinkedIn
              </label>
              <input
                value={linkedinUrl}
                onChange={(e) => setLinkedinUrl(e.target.value)}
                placeholder="https://linkedin.com/in/..."
                className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-xs text-slate-900 focus:border-emsi-600 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-white"
              />
            </div>
          </div>

          <div>
            <label className="mb-1 flex items-center gap-1 text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
              <FolderGit2 className="h-3.5 w-3.5" /> Projets réalisés
            </label>
            <textarea
              rows={2}
              value={projets}
              onChange={(e) => setProjets(e.target.value)}
              placeholder="Ex: IT-Network (Spring Boot 3 + React + LLM), eBank Microservices..."
              className="w-full rounded-xl border border-slate-300 bg-white p-3 text-sm text-slate-900 focus:border-emsi-600 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-white"
            />
          </div>

          {profile?.dateInscription && (
            <p className="flex items-center gap-1.5 text-xs text-slate-400">
              <Calendar className="h-3.5 w-3.5" />
              Membre depuis le {new Date(profile.dateInscription).toLocaleDateString('fr-FR')}
            </p>
          )}

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
            >
              Fermer
            </button>
            <button
              type="submit"
              disabled={saving}
              className="inline-flex items-center gap-1.5 rounded-xl bg-emsi-600 px-4 py-2 text-xs font-semibold text-white hover:bg-emsi-700 disabled:opacity-50"
            >
              <Save className="h-3.5 w-3.5" />
              {saving ? 'Enregistrement...' : 'Enregistrer mon profil'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
