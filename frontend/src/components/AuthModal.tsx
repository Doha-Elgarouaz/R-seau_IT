import React, { useState } from 'react';
import { Lock, ShieldCheck, Sparkles, X } from 'lucide-react';
import { api } from '../api';
import { AuthUser, RoleUtilisateur } from '../types';

interface Props {
  onClose: () => void;
  onSuccess: (user: AuthUser) => void;
}

export const AuthModal: React.FC<Props> = ({ onClose, onSuccess }) => {
  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [nom, setNom] = useState('');
  const [email, setEmail] = useState('');
  const [motDePasse, setMotDePasse] = useState('');
  const [role, setRole] = useState<RoleUtilisateur>('CANDIDAT');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const user =
        mode === 'login'
          ? await api.login(email, motDePasse)
          : await api.register(nom, email, motDePasse, role);
      onSuccess(user);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Erreur d’authentification');
    } finally {
      setLoading(false);
    }
  };

  const quickLogin = async (demoEmail: string) => {
    setError(null);
    setLoading(true);
    try {
      const user = await api.login(demoEmail, 'password123');
      onSuccess(user);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Erreur de connexion démo');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/65 p-4 backdrop-blur-sm">
      <div className="w-full max-w-md overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl dark:border-slate-800 dark:bg-slate-900">
        <div className="tech-grid-bg bg-slate-950 px-6 py-5 text-white">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2.5">
              <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-emsi-500 to-cyan-500">
                <ShieldCheck className="h-5 w-5 text-white" />
              </div>
              <div>
                <h2 className="text-base font-bold">
                  {mode === 'login' ? 'Accéder à IT-Network' : 'Rejoindre IT-Network'}
                </h2>
                <p className="text-xs text-slate-300">Authentification JWT & contrôle d’accès par rôle</p>
              </div>
            </div>
            <button onClick={onClose} className="rounded-lg p-1 text-slate-400 hover:bg-white/10 hover:text-white">
              <X className="h-5 w-5" />
            </button>
          </div>
        </div>

        <div className="p-6">
          <div className="mb-5 grid grid-cols-2 rounded-xl bg-slate-100 p-1 text-xs font-semibold dark:bg-slate-800">
            <button
              type="button"
              onClick={() => { setMode('login'); setError(null); }}
              className={`rounded-lg py-2 transition ${mode === 'login' ? 'bg-white text-emsi-600 shadow-sm dark:bg-slate-900 dark:text-white' : 'text-slate-600 dark:text-slate-400'}`}
            >
              Se connecter
            </button>
            <button
              type="button"
              onClick={() => { setMode('register'); setError(null); }}
              className={`rounded-lg py-2 transition ${mode === 'register' ? 'bg-white text-emsi-600 shadow-sm dark:bg-slate-900 dark:text-white' : 'text-slate-600 dark:text-slate-400'}`}
            >
              S'inscrire
            </button>
          </div>

          {error && (
            <div className="mb-4 rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700 dark:border-red-500/30 dark:bg-red-500/10 dark:text-red-300">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-3.5">
            {mode === 'register' && (
              <>
                <div>
                  <label className="mb-1 block text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
                    Nom complet
                  </label>
                  <input
                    required
                    value={nom}
                    onChange={(e) => setNom(e.target.value)}
                    placeholder="Ex: Doha El-Garouaz"
                    className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 focus:border-emsi-600 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-white"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
                    Rôle métier
                  </label>
                  <select
                    value={role}
                    onChange={(e) => setRole(e.target.value as RoleUtilisateur)}
                    className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 focus:border-emsi-600 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-white"
                  >
                    <option value="CANDIDAT">Candidat (Étudiant / Développeur IT)</option>
                    <option value="RESP_ENTREPRISE">Responsable entreprise (Recruteur)</option>
                  </select>
                </div>
              </>
            )}

            <div>
              <label className="mb-1 block text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
                Email professionnel ou académique
              </label>
              <input
                type="email"
                required
                autoComplete="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="prenom.nom@entreprise.ma"
                className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 focus:border-emsi-600 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-white"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
                Mot de passe
              </label>
              <input
                type="password"
                required
                minLength={6}
                autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
                value={motDePasse}
                onChange={(e) => setMotDePasse(e.target.value)}
                placeholder="Minimum 6 caractères"
                className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 focus:border-emsi-600 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-white"
              />
            </div>

            <button
              type="submit"
              disabled={loading}
              className="w-full rounded-xl bg-gradient-to-r from-emsi-600 to-indigo-600 py-2.5 text-sm font-semibold text-white shadow-md shadow-emsi-600/20 transition hover:brightness-110 disabled:opacity-50"
            >
              {loading ? 'Authentification...' : mode === 'login' ? 'Connexion sécurisée' : 'Créer mon compte'}
            </button>
          </form>

          <div className="mt-5 border-t border-slate-200 pt-4 dark:border-slate-800">
            <p className="mb-2.5 flex items-center gap-1.5 text-xs font-medium text-slate-500 dark:text-slate-400">
              <Sparkles className="h-3.5 w-3.5 text-emsi-500" />
              Accès rapide démo (mot de passe : <code className="font-mono">password123</code>)
            </p>
            <div className="grid grid-cols-3 gap-2 text-xs">
              <button
                type="button"
                disabled={loading}
                onClick={() => quickLogin('candidat@itnet.ma')}
                className="rounded-xl border border-slate-200 bg-slate-50 px-2 py-2 font-semibold text-slate-700 transition hover:border-emsi-300 hover:bg-emsi-50 hover:text-emsi-700 disabled:opacity-50 dark:border-slate-800 dark:bg-slate-950 dark:text-slate-300 dark:hover:border-emsi-500/40"
              >
                Candidat
              </button>
              <button
                type="button"
                disabled={loading}
                onClick={() => quickLogin('recruteur@itnet.ma')}
                className="rounded-xl border border-slate-200 bg-slate-50 px-2 py-2 font-semibold text-slate-700 transition hover:border-emerald-300 hover:bg-emerald-50 hover:text-emerald-700 disabled:opacity-50 dark:border-slate-800 dark:bg-slate-950 dark:text-slate-300 dark:hover:border-emerald-500/40"
              >
                Recruteur
              </button>
              <button
                type="button"
                disabled={loading}
                onClick={() => quickLogin('admin@itnet.ma')}
                className="rounded-xl border border-slate-200 bg-slate-50 px-2 py-2 font-semibold text-slate-700 transition hover:border-rose-300 hover:bg-rose-50 hover:text-rose-700 disabled:opacity-50 dark:border-slate-800 dark:bg-slate-950 dark:text-slate-300 dark:hover:border-rose-500/40"
              >
                Admin
              </button>
            </div>
          </div>

          <p className="mt-4 flex items-center justify-center gap-1.5 text-[11px] text-slate-400">
            <Lock className="h-3 w-3" />
            Mots de passe hachés (BCrypt) • Attribution de rôle vérifiée côté serveur
          </p>
        </div>
      </div>
    </div>
  );
};
