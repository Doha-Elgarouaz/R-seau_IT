import React, { useEffect, useMemo, useState } from 'react';
import {
  CalendarDays,
  CheckCircle2,
  ExternalLink,
  MapPin,
  PlusCircle,
  Users,
} from 'lucide-react';
import { api } from '../api';
import { AuthUser, EvenementItem, TypeEvenement } from '../types';
import { Avatar } from './ui';

interface Props {
  user: AuthUser | null;
  searchQuery: string;
  onRequireAuth: () => void;
}

export const EvenementsView: React.FC<Props> = ({ user, searchQuery, onRequireAuth }) => {
  const [events, setEvents] = useState<EvenementItem[]>([]);
  const [filterType, setFilterType] = useState<TypeEvenement | ''>('');
  const [showCreate, setShowCreate] = useState(false);

  const [titre, setTitre] = useState('');
  const [contenu, setContenu] = useState('');
  const [typeEvenement, setTypeEvenement] = useState<TypeEvenement>('MEETUP');
  const [dateEvenement, setDateEvenement] = useState('');
  const [lieu, setLieu] = useState('');
  const [lienVisio, setLienVisio] = useState('');
  const [capaciteMax, setCapaciteMax] = useState('50');

  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadEvents = async () => {
    try {
      setEvents(await api.getEvenements(filterType, user?.token));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur chargement événements.');
    }
  };

  useEffect(() => {
    loadEvents();
  }, [filterType, user]);

  const filtered = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return events;
    return events.filter((e) =>
      `${e.titre} ${e.contenu} ${e.lieu} ${e.auteurNom}`.toLowerCase().includes(q)
    );
  }, [events, searchQuery]);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user) return onRequireAuth();
    setError(null);
    setFeedback(null);
    try {
      const isoDate = dateEvenement.length === 16 ? `${dateEvenement}:00` : dateEvenement;
      await api.createEvenement(
        {
          titre,
          contenu,
          typeEvenement,
          dateEvenement: isoDate,
          lieu,
          lienVisio: lienVisio || undefined,
          capaciteMax: capaciteMax ? Number(capaciteMax) : null,
        },
        user.token
      );
      setTitre('');
      setContenu('');
      setDateEvenement('');
      setLieu('');
      setLienVisio('');
      setShowCreate(false);
      setFeedback('Événement IT publié avec succès.');
      await loadEvents();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Erreur création événement.');
    }
  };

  const handleToggleParticipate = async (ev: EvenementItem) => {
    if (!user) return onRequireAuth();
    setError(null);
    setFeedback(null);
    try {
      if (ev.inscrit) {
        await api.annulerParticipation(ev.id, user.token);
        setFeedback(`Désinscription confirmée pour « ${ev.titre} ».`);
      } else {
        await api.participerEvenement(ev.id, user.token);
        setFeedback(`Inscription confirmée pour « ${ev.titre} » !`);
      }
      await loadEvents();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Impossible de mettre à jour la participation.');
    }
  };

  const badgeType = (t: TypeEvenement) => {
    const map: Record<TypeEvenement, string> = {
      HACKATHON: 'bg-purple-100 text-purple-800 dark:bg-purple-500/20 dark:text-purple-300',
      CONFERENCE: 'bg-blue-100 text-blue-800 dark:bg-blue-500/20 dark:text-blue-300',
      MEETUP: 'bg-emerald-100 text-emerald-800 dark:bg-emerald-500/20 dark:text-emerald-300',
      ATELIER: 'bg-amber-100 text-amber-800 dark:bg-amber-500/20 dark:text-amber-300',
    };
    return map[t];
  };

  return (
    <div className="mx-auto max-w-6xl space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div>
          <h2 className="flex items-center gap-2 text-lg font-extrabold text-slate-900 dark:text-white">
            <CalendarDays className="h-5 w-5 text-indigo-500" />
            Événements IT — Hackathons, Meetups & Conférences
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            Extension du modèle <code className="font-mono">Evenement extends Post</code> (perspective PFA)
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <div className="flex flex-wrap gap-1 rounded-xl bg-slate-100 p-1 text-xs font-semibold dark:bg-slate-950">
            {(['', 'HACKATHON', 'CONFERENCE', 'MEETUP', 'ATELIER'] as const).map((t) => (
              <button
                key={t || 'ALL'}
                onClick={() => setFilterType(t)}
                className={`rounded-lg px-3 py-1.5 transition ${
                  filterType === t
                    ? 'bg-white text-emsi-600 shadow-sm dark:bg-slate-800 dark:text-white'
                    : 'text-slate-600 hover:text-slate-900 dark:text-slate-400'
                }`}
              >
                {t || 'Tous'}
              </button>
            ))}
          </div>

          <button
            onClick={() => (user ? setShowCreate(!showCreate) : onRequireAuth())}
            className="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-emsi-600 to-indigo-600 px-4 py-2 text-xs font-semibold text-white shadow-sm hover:brightness-110"
          >
            <PlusCircle className="h-4 w-4" />
            Organiser un événement
          </button>
        </div>
      </div>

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

      {showCreate && (
        <form
          onSubmit={handleCreate}
          className="space-y-3 rounded-2xl border border-indigo-200 bg-white p-5 shadow-sm dark:border-indigo-500/30 dark:bg-slate-900"
        >
          <h3 className="text-sm font-bold text-slate-900 dark:text-white">Nouvel événement IT</h3>
          <div className="grid gap-3 md:grid-cols-3">
            <input
              required
              value={titre}
              onChange={(e) => setTitre(e.target.value)}
              placeholder="Titre (ex: Hackathon IA EMSI)"
              className="rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-sm md:col-span-2 dark:border-slate-700 dark:bg-slate-950 dark:text-white"
            />
            <select
              value={typeEvenement}
              onChange={(e) => setTypeEvenement(e.target.value as TypeEvenement)}
              className="rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-sm dark:border-slate-700 dark:bg-slate-950 dark:text-white"
            >
              <option value="MEETUP">Meetup</option>
              <option value="HACKATHON">Hackathon</option>
              <option value="CONFERENCE">Conférence</option>
              <option value="ATELIER">Atelier</option>
            </select>
          </div>
          <div className="grid gap-3 md:grid-cols-3">
            <input
              type="datetime-local"
              required
              value={dateEvenement}
              onChange={(e) => setDateEvenement(e.target.value)}
              className="rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-xs dark:border-slate-700 dark:bg-slate-950 dark:text-white"
            />
            <input
              required
              value={lieu}
              onChange={(e) => setLieu(e.target.value)}
              placeholder="Lieu (ex: Casablanca ou En ligne)"
              className="rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-xs dark:border-slate-700 dark:bg-slate-950 dark:text-white"
            />
            <input
              type="number"
              min={1}
              value={capaciteMax}
              onChange={(e) => setCapaciteMax(e.target.value)}
              placeholder="Capacité max"
              className="rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-xs dark:border-slate-700 dark:bg-slate-950 dark:text-white"
            />
          </div>
          <input
            value={lienVisio}
            onChange={(e) => setLienVisio(e.target.value)}
            placeholder="Lien visio optionnel (https://...)"
            className="w-full rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-xs dark:border-slate-700 dark:bg-slate-950 dark:text-white"
          />
          <textarea
            required
            rows={3}
            value={contenu}
            onChange={(e) => setContenu(e.target.value)}
            placeholder="Programme, intervenants, prérequis techniques..."
            className="w-full rounded-xl border border-slate-300 bg-slate-50 p-3 text-sm dark:border-slate-700 dark:bg-slate-950 dark:text-white"
          />
          <div className="flex justify-end">
            <button
              type="submit"
              className="rounded-xl bg-emsi-600 px-4 py-2 text-xs font-semibold text-white hover:bg-emsi-700"
            >
              Publier l’événement
            </button>
          </div>
        </form>
      )}

      <div className="grid gap-4 md:grid-cols-2">
        {filtered.map((ev) => {
          const isFull = ev.capaciteMax != null && ev.nombreParticipants >= ev.capaciteMax;
          return (
            <div
              key={ev.id}
              className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:border-slate-300 dark:border-slate-800 dark:bg-slate-900"
            >
              <div>
                <div className="mb-3 flex items-center justify-between">
                  <span className={`rounded-md px-2.5 py-0.5 font-mono text-[11px] font-semibold ${badgeType(ev.typeEvenement)}`}>
                    {ev.typeEvenement}
                  </span>
                  <span className="font-mono text-xs text-slate-500">
                    {new Date(ev.dateEvenement).toLocaleString('fr-FR', {
                      day: '2-digit',
                      month: 'short',
                      hour: '2-digit',
                      minute: '2-digit',
                    })}
                  </span>
                </div>

                <div className="flex items-start gap-3">
                  <Avatar name={ev.auteurNom} size="md" />
                  <div>
                    <h3 className="text-base font-bold text-slate-900 dark:text-white">{ev.titre}</h3>
                    <p className="text-xs text-slate-500 dark:text-slate-400">Organisé par {ev.auteurNom}</p>
                  </div>
                </div>

                <p className="mt-3 text-sm leading-relaxed text-slate-700 dark:text-slate-300">{ev.contenu}</p>

                <div className="mt-3 flex flex-wrap gap-3 text-xs text-slate-600 dark:text-slate-400">
                  <span className="inline-flex items-center gap-1">
                    <MapPin className="h-3.5 w-3.5 text-emsi-500" /> {ev.lieu}
                  </span>
                  <span className="inline-flex items-center gap-1">
                    <Users className="h-3.5 w-3.5 text-indigo-500" />
                    {ev.nombreParticipants}
                    {ev.capaciteMax ? ` / ${ev.capaciteMax}` : ''} participant(s)
                  </span>
                  {ev.lienVisio && (
                    <a
                      href={ev.lienVisio}
                      target="_blank"
                      rel="noreferrer"
                      className="inline-flex items-center gap-1 font-semibold text-emsi-600 hover:underline dark:text-cyan-400"
                    >
                      <ExternalLink className="h-3.5 w-3.5" /> Visio
                    </a>
                  )}
                </div>
              </div>

              <div className="mt-4 flex items-center justify-end border-t border-slate-100 pt-3 dark:border-slate-800">
                <button
                  onClick={() => handleToggleParticipate(ev)}
                  disabled={!ev.inscrit && isFull}
                  className={`inline-flex items-center gap-1.5 rounded-xl px-4 py-1.5 text-xs font-semibold transition disabled:opacity-50 ${
                    ev.inscrit
                      ? 'border border-emerald-300 bg-emerald-50 text-emerald-700 hover:bg-emerald-100 dark:border-emerald-500/30 dark:bg-emerald-500/15 dark:text-emerald-300'
                      : 'bg-emsi-600 text-white hover:bg-emsi-700'
                  }`}
                >
                  <CheckCircle2 className="h-3.5 w-3.5" />
                  {ev.inscrit ? 'Inscrit (se désinscrire)' : isFull ? 'Complet' : 'Participer'}
                </button>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};
