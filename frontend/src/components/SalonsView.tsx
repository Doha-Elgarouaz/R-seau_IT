import React, { useEffect, useMemo, useState } from 'react';
import {
  Bot,
  FileText,
  Flag,
  HelpCircle,
  ListChecks,
  Lock,
  MessageCircle,
  PlusCircle,
  RefreshCw,
  Send,
  Sparkles,
  Users,
} from 'lucide-react';
import { api } from '../api';
import {
  AdhesionItem,
  AuthUser,
  MessageItem,
  SalonItem,
  SessionChatItem,
  VisibiliteSalon,
} from '../types';
import { Avatar, relativeTime } from './ui';

interface Props {
  user: AuthUser | null;
  searchQuery: string;
  onRequireAuth: () => void;
}

type SmartAction =
  | 'RESUMER'
  | 'EXTRAIRE_QUESTIONS'
  | 'GENERER_FAQ'
  | 'COMPTE_RENDU'
  | 'REFORMULER'
  | 'ASSISTER';

export const SalonsView: React.FC<Props> = ({ user, searchQuery, onRequireAuth }) => {
  const [salons, setSalons] = useState<SalonItem[]>([]);
  const [selectedSalon, setSelectedSalon] = useState<SalonItem | null>(null);
  const [sessions, setSessions] = useState<SessionChatItem[]>([]);
  const [session, setSession] = useState<SessionChatItem | null>(null);
  const [messages, setMessages] = useState<MessageItem[]>([]);
  const [pendingAdhesions, setPendingAdhesions] = useState<AdhesionItem[]>([]);

  const [showCreate, setShowCreate] = useState(false);
  const [nom, setNom] = useState('');
  const [theme, setTheme] = useState('');
  const [visibilite, setVisibilite] = useState<VisibiliteSalon>('PUBLIC');

  const [newMessage, setNewMessage] = useState('');
  const [aiPrompt, setAiPrompt] = useState('');
  const [aiLoading, setAiLoading] = useState(false);
  const [aiWarning, setAiWarning] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadSalons = async () => {
    try {
      setSalons(await api.getSalons(user?.token));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur chargement des salons.');
    }
  };

  useEffect(() => {
    loadSalons();
  }, [user]);

  useEffect(() => {
    if (!session) return;
    const ws = (window as unknown as { __itnetWs?: WebSocket }).__itnetWs;
    if (ws && ws.readyState === WebSocket.OPEN) {
      ws.send(JSON.stringify({ type: 'SUBSCRIBE_SESSION', sessionId: session.id }));
    }
    const handler = (e: Event) => {
      const detail = (e as CustomEvent<{ sessionId: number; payload: MessageItem }>).detail;
      if (detail && detail.sessionId === session.id && detail.payload) {
        setMessages((prev) =>
          prev.some((m) => m.id === detail.payload.id) ? prev : [...prev, detail.payload]
        );
      }
    };
    window.addEventListener('itnetwork:chat_message', handler);
    return () => window.removeEventListener('itnetwork:chat_message', handler);
  }, [session?.id]);

  const filteredSalons = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return salons;
    return salons.filter((s) => `${s.nom} ${s.theme}`.toLowerCase().includes(q));
  }, [salons, searchQuery]);

  const openSalon = async (salon: SalonItem) => {
    if (!user) return onRequireAuth();
    setError(null);
    setAiWarning(null);
    setSelectedSalon(salon);
    try {
      const [active, allSessions] = await Promise.all([
        api.getSessionActive(salon.id, user.token),
        api.getSessions(salon.id, user.token),
      ]);
      setSession(active);
      setSessions(allSessions);
      setMessages(await api.getMessages(active.id, user.token));
      if (salon.createurId === user.userId) {
        setPendingAdhesions(await api.getAdhesionsEnAttente(salon.id, user.token));
      } else {
        setPendingAdhesions([]);
      }
    } catch (e) {
      setSession(null);
      setSessions([]);
      setMessages([]);
      setError(e instanceof Error ? e.message : 'Accès impossible au salon.');
    }
  };

  const switchSession = async (targetSession: SessionChatItem) => {
    if (!user) return;
    setSession(targetSession);
    setMessages(await api.getMessages(targetSession.id, user.token));
  };

  const handleCreateSalon = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user) return onRequireAuth();
    setError(null);
    try {
      const created = await api.createSalon({ nom, theme, visibilite }, user.token);
      setNom('');
      setTheme('');
      setShowCreate(false);
      await loadSalons();
      await openSalon(created);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur création salon.');
    }
  };

  const handleRejoindre = async (salon: SalonItem) => {
    if (!user) return onRequireAuth();
    setError(null);
    setFeedback(null);
    try {
      const res = await api.rejoindreSalon(salon.id, user.token);
      setFeedback(
        res.statut === 'APPROUVEE'
          ? `Adhésion approuvée pour « ${salon.nom} ».`
          : `Demande d'adhésion envoyée pour « ${salon.nom} » (statut : EN_ATTENTE).`
      );
      await loadSalons();
      if (res.statut === 'APPROUVEE') {
        await openSalon({ ...salon, monStatutAdhesion: 'APPROUVEE' });
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Impossible de rejoindre le salon.');
    }
  };

  const handleSendMessage = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user || !session) return;
    setError(null);
    try {
      await api.sendMessage(session.id, newMessage, user.token);
      setNewMessage('');
      setMessages(await api.getMessages(session.id, user.token));
      await loadSalons();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Envoi impossible.');
    }
  };

  const handleAssistant = async (action: SmartAction) => {
    if (!user || !session) return;
    setError(null);
    setAiWarning(null);
    setAiLoading(true);
    try {
      const res = await api.askAssistant(session.id, action, aiPrompt, user.token);
      if (!res.disponible) {
        setAiWarning(res.avertissement || 'Assistant IA momentanément indisponible.');
      } else {
        setAiPrompt('');
        setMessages(await api.getMessages(session.id, user.token));
        await loadSalons();
      }
    } catch (e) {
      setAiWarning(e instanceof Error ? e.message : 'Assistant IA indisponible.');
    } finally {
      setAiLoading(false);
    }
  };

  const handleApproveMember = async (membreId: number, approuver: boolean) => {
    if (!user || !selectedSalon) return;
    try {
      if (approuver) {
        await api.approuverAdhesion(selectedSalon.id, membreId, user.token);
      } else {
        await api.refuserAdhesion(selectedSalon.id, membreId, user.token);
      }
      setPendingAdhesions(await api.getAdhesionsEnAttente(selectedSalon.id, user.token));
      await loadSalons();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur de validation.');
    }
  };

  return (
    <div className="mx-auto grid max-w-7xl gap-6 lg:grid-cols-12">
      {/* Sidebar salons avec activité & métadonnées */}
      <aside className="space-y-4 lg:col-span-4">
        <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="mb-3 flex items-center justify-between">
            <h2 className="flex items-center gap-2 text-base font-extrabold text-slate-900 dark:text-white">
              <Users className="h-4 w-4 text-indigo-500" />
              Salons thématiques
            </h2>
            <button
              onClick={() => (user ? setShowCreate(!showCreate) : onRequireAuth())}
              className="inline-flex items-center gap-1 rounded-xl bg-emsi-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emsi-700"
            >
              <PlusCircle className="h-3.5 w-3.5" />
              Créer
            </button>
          </div>

          {showCreate && (
            <form
              onSubmit={handleCreateSalon}
              className="mb-4 space-y-2.5 rounded-xl border border-slate-200 bg-slate-50 p-3 dark:border-slate-800 dark:bg-slate-950"
            >
              <input
                required
                value={nom}
                onChange={(e) => setNom(e.target.value)}
                placeholder="Nom du salon"
                className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs dark:border-slate-700 dark:bg-slate-900 dark:text-white"
              />
              <input
                required
                value={theme}
                onChange={(e) => setTheme(e.target.value)}
                placeholder="Thème (ex: Spring Boot, React, Docker)"
                className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs dark:border-slate-700 dark:bg-slate-900 dark:text-white"
              />
              <select
                value={visibilite}
                onChange={(e) => setVisibilite(e.target.value as VisibiliteSalon)}
                className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs dark:border-slate-700 dark:bg-slate-900 dark:text-white"
              >
                <option value="PUBLIC">Public (adhésion immédiate)</option>
                <option value="PRIVE">Privé (validation créateur)</option>
              </select>
              <button type="submit" className="w-full rounded-xl bg-emsi-600 py-2 text-xs font-semibold text-white">
                Créer le salon
              </button>
            </form>
          )}

          <div className="space-y-2.5">
            {filteredSalons.map((salon) => (
              <div
                key={salon.id}
                className={`rounded-xl border p-3.5 transition ${
                  selectedSalon?.id === salon.id
                    ? 'border-emsi-600 bg-emsi-50/50 dark:border-emsi-500 dark:bg-emsi-500/10'
                    : 'border-slate-200 bg-white hover:border-slate-300 dark:border-slate-800 dark:bg-slate-950/60'
                }`}
              >
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="flex items-center gap-1.5 text-sm font-bold text-slate-900 dark:text-white">
                      {salon.visibilite === 'PRIVE' && <Lock className="h-3.5 w-3.5 text-amber-500" />}
                      {salon.nom}
                    </p>
                    <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">{salon.theme}</p>
                  </div>
                  {user && (
                    <button
                      onClick={() => api.signalerSalon(salon.id, user.token).then(() => setFeedback('Salon signalé.'))}
                      className="text-slate-400 hover:text-amber-500"
                      title="Signaler ce salon"
                    >
                      <Flag className="h-3.5 w-3.5" />
                    </button>
                  )}
                </div>

                {/* Activité du salon */}
                <div className="mt-2 flex flex-wrap gap-2 font-mono text-[10px] text-slate-500 dark:text-slate-400">
                  <span>{salon.nombreMembres} membre{salon.nombreMembres > 1 ? 's' : ''}</span>
                  <span>•</span>
                  <span>{salon.nombreMessages} message{salon.nombreMessages > 1 ? 's' : ''}</span>
                  <span>•</span>
                  <span>{relativeTime(salon.derniereActivite)}</span>
                </div>

                <div className="mt-3 flex items-center justify-between">
                  <span className="font-mono text-[10px] font-semibold text-slate-500 dark:text-slate-400">
                    {salon.visibilite} • {salon.monStatutAdhesion ?? 'NON MEMBRE'}
                  </span>
                  {salon.monStatutAdhesion === 'APPROUVEE' ? (
                    <button
                      onClick={() => openSalon(salon)}
                      className="rounded-lg bg-slate-900 px-3 py-1 text-xs font-semibold text-white hover:bg-slate-800 dark:bg-emsi-600 dark:hover:bg-emsi-700"
                    >
                      Ouvrir
                    </button>
                  ) : salon.monStatutAdhesion === 'EN_ATTENTE' ? (
                    <span className="rounded-full bg-amber-100 px-2.5 py-0.5 font-mono text-[10px] font-semibold text-amber-800 dark:bg-amber-500/20 dark:text-amber-300">
                      EN ATTENTE
                    </span>
                  ) : (
                    <button
                      onClick={() => handleRejoindre(salon)}
                      className="rounded-lg bg-emsi-600 px-3 py-1 text-xs font-semibold text-white hover:bg-emsi-700"
                    >
                      Rejoindre
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        </div>
      </aside>

      {/* Workspace SessionChat & Assistant IA enrichi */}
      <section className="space-y-4 lg:col-span-8">
        {feedback && (
          <div className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-2 text-xs text-emerald-800 dark:border-emerald-500/30 dark:bg-emerald-500/10 dark:text-emerald-300">
            {feedback}
          </div>
        )}
        {error && (
          <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-2 text-xs text-red-800 dark:border-red-500/30 dark:bg-red-500/10 dark:text-red-300">
            {error}
          </div>
        )}

        {selectedSalon && session ? (
          <div className="flex h-[680px] flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200 px-5 py-3.5 dark:border-slate-800">
              <div>
                <h3 className="text-base font-bold text-slate-900 dark:text-white">{selectedSalon.nom}</h3>
                <p className="font-mono text-[11px] text-slate-500 dark:text-slate-400">
                  Session #{session.id} ({session.statut}) • {selectedSalon.theme}
                </p>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                {sessions.length > 1 && (
                  <select
                    value={session.id}
                    onChange={(e) => {
                      const found = sessions.find((s) => s.id === Number(e.target.value));
                      if (found) switchSession(found);
                    }}
                    className="rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1 font-mono text-[11px] dark:border-slate-700 dark:bg-slate-950 dark:text-slate-300"
                  >
                    {sessions.map((s) => (
                      <option key={s.id} value={s.id}>
                        Session #{s.id} ({s.statut})
                      </option>
                    ))}
                  </select>
                )}
                <button
                  onClick={() => user && api.getMessages(session.id, user.token).then(setMessages)}
                  className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-semibold text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
                >
                  <RefreshCw className="h-3.5 w-3.5" /> Actualiser
                </button>
                {user?.userId === selectedSalon.createurId && (
                  <button
                    onClick={() =>
                      user &&
                      api.nouvelleSession(selectedSalon.id, user.token).then((s) => {
                        setSession(s);
                        setSessions((prev) => [s, ...prev.map((x) => ({ ...x, statut: 'CLOTUREE' as const }))]);
                        setMessages([]);
                      })
                    }
                    className="rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-semibold text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300"
                  >
                    Nouvelle session
                  </button>
                )}
              </div>
            </div>

            {pendingAdhesions.length > 0 && (
              <div className="border-b border-amber-200 bg-amber-50 px-5 py-2.5 text-xs dark:border-amber-500/30 dark:bg-amber-500/10">
                <p className="mb-1.5 font-semibold text-amber-900 dark:text-amber-300">
                  Demandes d'adhésion en attente :
                </p>
                <div className="flex flex-wrap gap-2">
                  {pendingAdhesions.map((a) => (
                    <div
                      key={a.utilisateurId}
                      className="flex items-center gap-2 rounded-lg bg-white px-3 py-1 shadow-sm dark:bg-slate-900"
                    >
                      <span className="font-semibold">{a.utilisateurNom}</span>
                      <button
                        onClick={() => handleApproveMember(a.utilisateurId, true)}
                        className="font-semibold text-emerald-600 hover:underline"
                      >
                        Approuver
                      </button>
                      <button
                        onClick={() => handleApproveMember(a.utilisateurId, false)}
                        className="font-semibold text-rose-600 hover:underline"
                      >
                        Refuser
                      </button>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {/* Messages */}
            <div className="flex-1 space-y-3.5 overflow-y-auto p-5">
              {messages.map((m) => (
                <div
                  key={m.id}
                  className={`flex items-start gap-2.5 ${
                    m.emetteurId === user?.userId && !m.estGenereParIA ? 'flex-row-reverse' : ''
                  }`}
                >
                  {m.estGenereParIA ? (
                    <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-indigo-600 to-cyan-500 text-white shadow-sm">
                      <Bot className="h-4 w-4" />
                    </div>
                  ) : (
                    <Avatar name={m.emetteurNom} size="sm" />
                  )}

                  <div
                    className={`max-w-[82%] rounded-2xl px-4 py-2.5 text-sm ${
                      m.estGenereParIA
                        ? 'border border-indigo-200 bg-gradient-to-br from-indigo-50 to-cyan-50/70 text-slate-900 dark:border-indigo-500/30 dark:from-indigo-500/15 dark:to-cyan-500/10 dark:text-slate-100'
                        : m.emetteurId === user?.userId
                          ? 'bg-gradient-to-r from-emsi-600 to-indigo-600 text-white'
                          : 'bg-slate-100 text-slate-900 dark:bg-slate-800 dark:text-slate-100'
                    }`}
                  >
                    <div className="mb-1 flex items-center gap-2 text-[11px] font-semibold opacity-80">
                      <span>{m.emetteurNom}</span>
                      {m.estGenereParIA && (
                        <span className="inline-flex items-center gap-0.5 rounded bg-indigo-600/15 px-1.5 py-0.2 font-mono text-[10px] text-indigo-700 dark:text-cyan-300">
                          <Sparkles className="h-2.5 w-2.5" /> LLM
                        </span>
                      )}
                      <span>• {relativeTime(m.dateMessage)}</span>
                    </div>
                    <p className="whitespace-pre-line leading-relaxed">{m.contenu}</p>
                  </div>
                </div>
              ))}
            </div>

            {aiWarning && (
              <div className="mx-4 mb-2 rounded-xl border border-amber-300 bg-amber-50 px-3 py-2 text-xs text-amber-800 dark:border-amber-500/30 dark:bg-amber-500/10 dark:text-amber-300">
                {aiWarning}
              </div>
            )}

            {/* Barre Assistant LLM intelligente */}
            <div className="space-y-2 border-t border-slate-200 bg-gradient-to-r from-indigo-50/80 to-cyan-50/60 px-4 py-3 dark:border-slate-800 dark:from-indigo-950/40 dark:to-slate-900">
              <div className="flex flex-wrap items-center gap-1.5">
                <span className="mr-1 inline-flex items-center gap-1 font-mono text-[11px] font-bold text-indigo-700 dark:text-cyan-300">
                  <Bot className="h-4 w-4" /> Outils IA :
                </span>
                <button
                  type="button"
                  disabled={aiLoading || session.statut !== 'ACTIVE'}
                  onClick={() => handleAssistant('RESUMER')}
                  className="rounded-lg bg-indigo-600 px-2.5 py-1 text-[11px] font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
                >
                  Résumer
                </button>
                <button
                  type="button"
                  disabled={aiLoading || session.statut !== 'ACTIVE'}
                  onClick={() => handleAssistant('EXTRAIRE_QUESTIONS')}
                  className="inline-flex items-center gap-1 rounded-lg bg-indigo-600 px-2.5 py-1 text-[11px] font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
                >
                  <HelpCircle className="h-3 w-3" /> Extraire questions
                </button>
                <button
                  type="button"
                  disabled={aiLoading || session.statut !== 'ACTIVE'}
                  onClick={() => handleAssistant('GENERER_FAQ')}
                  className="inline-flex items-center gap-1 rounded-lg bg-indigo-600 px-2.5 py-1 text-[11px] font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
                >
                  <ListChecks className="h-3 w-3" /> Générer FAQ
                </button>
                <button
                  type="button"
                  disabled={aiLoading || session.statut !== 'ACTIVE'}
                  onClick={() => handleAssistant('COMPTE_RENDU')}
                  className="inline-flex items-center gap-1 rounded-lg bg-indigo-600 px-2.5 py-1 text-[11px] font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
                >
                  <FileText className="h-3 w-3" /> Compte rendu
                </button>
                <button
                  type="button"
                  disabled={aiLoading || session.statut !== 'ACTIVE'}
                  onClick={() => handleAssistant('REFORMULER')}
                  className="rounded-lg border border-indigo-300 bg-white px-2.5 py-1 text-[11px] font-semibold text-indigo-700 hover:bg-indigo-50 disabled:opacity-50 dark:border-indigo-500/40 dark:bg-slate-900 dark:text-cyan-300"
                >
                  Reformuler
                </button>
              </div>

              <div className="flex gap-2">
                <input
                  value={aiPrompt}
                  onChange={(e) => setAiPrompt(e.target.value)}
                  disabled={session.statut !== 'ACTIVE'}
                  placeholder="Question technique (Spring Boot, React, Docker...) ou texte à reformuler..."
                  className="flex-1 rounded-xl border border-indigo-200 bg-white px-3 py-1.5 text-xs text-slate-900 focus:outline-none disabled:opacity-50 dark:border-indigo-500/30 dark:bg-slate-950 dark:text-white"
                />
                <button
                  type="button"
                  disabled={aiLoading || session.statut !== 'ACTIVE'}
                  onClick={() => handleAssistant('ASSISTER')}
                  className="rounded-xl bg-slate-900 px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-slate-950 disabled:opacity-50 dark:bg-cyan-600"
                >
                  {aiLoading ? 'Analyse...' : 'Assistant Tech'}
                </button>
              </div>
            </div>

            {/* Saisie message humain */}
            <form onSubmit={handleSendMessage} className="flex gap-2 border-t border-slate-200 p-3 dark:border-slate-800">
              <input
                value={newMessage}
                onChange={(e) => setNewMessage(e.target.value)}
                disabled={session.statut !== 'ACTIVE'}
                placeholder={
                  session.statut === 'ACTIVE'
                    ? 'Écrire un message dans la session de chat...'
                    : 'Cette session est clôturée (lecture seule).'
                }
                className="flex-1 rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-sm text-slate-900 focus:border-emsi-600 focus:bg-white focus:outline-none disabled:opacity-50 dark:border-slate-700 dark:bg-slate-950 dark:text-white"
              />
              <button
                type="submit"
                disabled={session.statut !== 'ACTIVE'}
                className="inline-flex items-center gap-1.5 rounded-xl bg-emsi-600 px-4 py-2 text-xs font-semibold text-white hover:bg-emsi-700 disabled:opacity-50"
              >
                <Send className="h-3.5 w-3.5" /> Envoyer
              </button>
            </form>
          </div>
        ) : (
          <div className="flex h-96 flex-col items-center justify-center rounded-2xl border border-dashed border-slate-300 bg-white p-8 text-center dark:border-slate-700 dark:bg-slate-900">
            <MessageCircle className="mb-3 h-10 w-10 text-slate-300 dark:text-slate-600" />
            <p className="text-sm font-bold text-slate-700 dark:text-slate-200">
              Sélectionnez ou rejoignez un salon thématique
            </p>
            <p className="mt-1 max-w-md text-xs text-slate-500 dark:text-slate-400">
              Collaborez en sessions de chat et utilisez l'assistant LLM pour résumer, extraire les questions clés, générer une FAQ ou un compte rendu.
            </p>
          </div>
        )}
      </section>
    </div>
  );
};
