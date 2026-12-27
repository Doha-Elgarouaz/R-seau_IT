import React, { useEffect, useState } from 'react';
import { Check, EyeOff, ShieldAlert, Trash2 } from 'lucide-react';
import { api } from '../api';
import { AuthUser, ModerationQueue, SignalementItem } from '../types';
import { relativeTime } from './ui';

interface Props {
  user: AuthUser;
}

export const ModerationView: React.FC<Props> = ({ user }) => {
  const [queue, setQueue] = useState<ModerationQueue | null>(null);
  const [filterType, setFilterType] = useState<'ALL' | 'POST' | 'COMMENTAIRE' | 'SALON'>('ALL');
  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadQueue = async () => {
    try {
      setQueue(await api.getSignalements(user.token));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur chargement modération.');
    }
  };

  useEffect(() => {
    loadQueue();
  }, [user]);

  const handleAction = async (item: SignalementItem, action: 'VALIDER' | 'MASQUER' | 'SUPPRIMER') => {
    setError(null);
    setFeedback(null);
    try {
      if (item.typeContenu === 'POST') await api.modererPost(item.id, action, user.token);
      if (item.typeContenu === 'COMMENTAIRE') await api.modererCommentaire(item.id, action, user.token);
      if (item.typeContenu === 'SALON') await api.modererSalon(item.id, action, user.token);
      setFeedback(`${item.typeContenu} #${item.id} traité (${action}).`);
      await loadQueue();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur lors de la modération.');
    }
  };

  const postsCount = queue?.posts.length ?? 0;
  const commentsCount = queue?.commentaires.length ?? 0;
  const salonsCount = queue?.salons.length ?? 0;
  const allItems: SignalementItem[] = queue
    ? [...queue.posts, ...queue.commentaires, ...queue.salons].filter(
        (i) => filterType === 'ALL' || i.typeContenu === filterType
      )
    : [];

  return (
    <div className="mx-auto max-w-5xl space-y-5">
      <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <h2 className="flex items-center gap-2 text-lg font-extrabold text-slate-900 dark:text-white">
          <ShieldAlert className="h-5 w-5 text-rose-600" />
          Tableau de bord de modération
        </h2>
        <p className="text-xs text-slate-500 dark:text-slate-400">
          File des contenus signalés — accès contrôlé au rôle <code className="font-mono">ADMIN</code>
        </p>

        <div className="mt-4 grid grid-cols-3 gap-3">
          <div className="rounded-xl border border-slate-200 bg-slate-50 p-3 dark:border-slate-800 dark:bg-slate-950">
            <p className="font-mono text-xl font-bold text-slate-900 dark:text-white">{postsCount}</p>
            <p className="text-xs text-slate-500">Posts signalés</p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-slate-50 p-3 dark:border-slate-800 dark:bg-slate-950">
            <p className="font-mono text-xl font-bold text-slate-900 dark:text-white">{commentsCount}</p>
            <p className="text-xs text-slate-500">Commentaires signalés</p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-slate-50 p-3 dark:border-slate-800 dark:bg-slate-950">
            <p className="font-mono text-xl font-bold text-slate-900 dark:text-white">{salonsCount}</p>
            <p className="text-xs text-slate-500">Salons signalés</p>
          </div>
        </div>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {(['ALL', 'POST', 'COMMENTAIRE', 'SALON'] as const).map((t) => (
          <button
            key={t}
            onClick={() => setFilterType(t)}
            className={`rounded-xl px-3.5 py-1.5 font-mono text-xs font-semibold transition ${
              filterType === t
                ? 'bg-slate-900 text-white dark:bg-emsi-600'
                : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50 dark:border-slate-800 dark:bg-slate-900 dark:text-slate-400'
            }`}
          >
            {t === 'ALL' ? 'TOUS' : t}
          </button>
        ))}
      </div>

      {feedback && (
        <div className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-2.5 text-xs text-emerald-800 dark:border-emerald-500/30 dark:bg-emerald-500/10 dark:text-emerald-300">
          {feedback}
        </div>
      )}
      {error && (
        <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-xs text-red-800 dark:border-red-500/30 dark:bg-red-500/10 dark:text-red-300">
          {error}
        </div>
      )}

      {allItems.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center text-sm text-slate-500 dark:border-slate-700 dark:bg-slate-900">
          Aucun contenu signalé dans cette catégorie.
        </div>
      ) : (
        <div className="space-y-3">
          {allItems.map((item) => (
            <div
              key={`${item.typeContenu}-${item.id}`}
              className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-amber-200 bg-white p-4 shadow-sm dark:border-amber-500/30 dark:bg-slate-900"
            >
              <div className="max-w-xl">
                <div className="mb-1.5 flex items-center gap-2">
                  <span className="rounded-md bg-amber-100 px-2 py-0.5 font-mono text-[10px] font-bold text-amber-800 dark:bg-amber-500/20 dark:text-amber-300">
                    {item.typeContenu} #{item.id}
                  </span>
                  <span className="text-xs font-semibold text-slate-600 dark:text-slate-300">
                    Par {item.auteurNom}
                  </span>
                  <span className="text-[11px] text-slate-400">• {relativeTime(item.date)}</span>
                </div>
                <p className="text-sm text-slate-800 dark:text-slate-200">{item.extrait}</p>
              </div>
              <div className="flex items-center gap-2">
                <button
                  onClick={() => handleAction(item, 'VALIDER')}
                  className="inline-flex items-center gap-1 rounded-xl bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700"
                >
                  <Check className="h-3.5 w-3.5" /> Valider
                </button>
                <button
                  onClick={() => handleAction(item, 'MASQUER')}
                  className="inline-flex items-center gap-1 rounded-xl bg-amber-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-amber-700"
                >
                  <EyeOff className="h-3.5 w-3.5" /> Masquer
                </button>
                <button
                  onClick={() => handleAction(item, 'SUPPRIMER')}
                  className="inline-flex items-center gap-1 rounded-xl bg-rose-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-rose-700"
                >
                  <Trash2 className="h-3.5 w-3.5" /> Supprimer
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
