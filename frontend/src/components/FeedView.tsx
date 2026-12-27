import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowRight,
  Bot,
  Briefcase,
  ChevronDown,
  ChevronUp,
  Flag,
  Github,
  Hash,
  Linkedin,
  MessageSquare,
  Send,
  Sparkles,
  UserCheck,
  Users,
} from 'lucide-react';
import { api } from '../api';
import {
  AuthUser,
  OffreItem,
  OffreRecommandation,
  PostItem,
  SalonItem,
  UserProfile,
} from '../types';
import { Avatar, RoleBadge, relativeTime } from './ui';

interface Props {
  user: AuthUser | null;
  searchQuery: string;
  onRequireAuth: () => void;
  onNavigate: (tab: 'feed' | 'offres' | 'salons' | 'moderation') => void;
  onOpenProfile: () => void;
}

type FeedFilter = 'ALL' | 'MINE' | 'DISCUSSED';

const TECH_TAGS = ['#SpringBoot', '#React', '#DevOps', '#PFE', '#IA'];

export const FeedView: React.FC<Props> = ({
  user,
  searchQuery,
  onRequireAuth,
  onNavigate,
  onOpenProfile,
}) => {
  const [posts, setPosts] = useState<PostItem[]>([]);
  const [offres, setOffres] = useState<OffreItem[]>([]);
  const [recommandations, setRecommandations] = useState<OffreRecommandation[]>([]);
  const [salons, setSalons] = useState<SalonItem[]>([]);
  const [profile, setProfile] = useState<UserProfile | null>(null);

  const [contenu, setContenu] = useState('');
  const [filter, setFilter] = useState<FeedFilter>('ALL');
  const [expandedComments, setExpandedComments] = useState<Record<number, boolean>>({});
  const [commentInputs, setCommentInputs] = useState<Record<number, string>>({});
  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadFeed = async () => {
    try {
      const [p, o, s] = await Promise.all([
        api.getPosts(),
        api.getOffres(),
        api.getSalons(user?.token),
      ]);
      setPosts(p);
      setOffres(o);
      setSalons(s);

      if (user) {
        api.getProfile(user.token).then(setProfile).catch(() => {});
        if (user.role === 'CANDIDAT') {
          api.getRecommandations(user.token).then(setRecommandations).catch(() => {});
        } else {
          setRecommandations([]);
        }
      } else {
        setProfile(null);
        setRecommandations([]);
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur lors du chargement du fil.');
    }
  };

  useEffect(() => {
    loadFeed();
  }, [user]);

  const filteredPosts = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return posts.filter((p) => {
      if (filter === 'MINE' && user && p.auteurId !== user.userId) return false;
      if (filter === 'DISCUSSED' && p.commentaires.length === 0) return false;
      if (q) {
        const hay = `${p.auteurNom} ${p.contenu}`.toLowerCase();
        return hay.includes(q);
      }
      return true;
    });
  }, [posts, filter, searchQuery, user]);

  const openOffres = useMemo(() => offres.filter((o) => o.ouverte).slice(0, 3), [offres]);
  const skillsList = useMemo(
    () =>
      (profile?.competences || '')
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean)
        .slice(0, 6),
    [profile]
  );

  const handlePublish = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user) return onRequireAuth();
    setError(null);
    setFeedback(null);
    try {
      await api.createPost(contenu, user.token);
      setContenu('');
      setFeedback('Publication diffusée sur le fil IT.');
      await loadFeed();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Impossible de publier.');
    }
  };

  const handleComment = async (postId: number) => {
    if (!user) return onRequireAuth();
    const texte = commentInputs[postId] || '';
    setError(null);
    try {
      await api.addComment(postId, texte, user.token);
      setCommentInputs((prev) => ({ ...prev, [postId]: '' }));
      setExpandedComments((prev) => ({ ...prev, [postId]: true }));
      await loadFeed();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Impossible de commenter.');
    }
  };

  const handleReportPost = async (postId: number) => {
    if (!user) return onRequireAuth();
    try {
      await api.signalerPost(postId, user.token);
      setFeedback('Post signalé à l’administrateur pour modération.');
      await loadFeed();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur lors du signalement.');
    }
  };

  const handleReportComment = async (commentId: number) => {
    if (!user) return onRequireAuth();
    try {
      await api.signalerCommentaire(commentId, user.token);
      setFeedback('Commentaire signalé pour modération.');
      await loadFeed();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Erreur lors du signalement.');
    }
  };

  const appendTag = (tag: string) => {
    setContenu((prev) => (prev.includes(tag) ? prev : `${prev}${prev && !prev.endsWith(' ') ? ' ' : ''}${tag} `));
  };

  return (
    <div className="mx-auto max-w-7xl space-y-6">
      {!user && (
        <section className="tech-grid-bg relative overflow-hidden rounded-3xl border border-slate-800 bg-slate-950 px-6 py-7 text-white shadow-xl sm:px-9">
          <div className="grid items-center gap-6 lg:grid-cols-3">
            <div className="space-y-3 lg:col-span-2">
              <span className="inline-flex items-center gap-1.5 rounded-full border border-cyan-400/30 bg-cyan-500/10 px-3 py-1 font-mono text-[11px] font-semibold text-cyan-300">
                <Sparkles className="h-3.5 w-3.5" />
                PLATEFORME IT & MATCHING IA
              </span>
              <h2 className="text-2xl font-extrabold tracking-tight sm:text-3xl">
                Partagez votre veille technique, décrochez un stage ou un poste IT.
              </h2>
              <p className="max-w-2xl text-sm leading-relaxed text-slate-300">
                Un espace unifié dédié à l’IT : profil développeur avec portfolio, matching intelligent CV/offres, suivi visuel des candidatures et salons thématiques assistés par LLM.
              </p>
              <div className="flex flex-wrap gap-3 pt-1">
                <button
                  onClick={onRequireAuth}
                  className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-emsi-500 to-cyan-500 px-5 py-2.5 text-sm font-semibold text-white shadow-lg shadow-emsi-500/25 transition hover:brightness-110"
                >
                  Rejoindre la plateforme
                  <ArrowRight className="h-4 w-4" />
                </button>
                <button
                  onClick={() => onNavigate('offres')}
                  className="inline-flex items-center gap-2 rounded-xl border border-white/15 bg-white/5 px-4 py-2.5 text-sm font-semibold text-slate-100 transition hover:bg-white/10"
                >
                  <Briefcase className="h-4 w-4 text-cyan-300" />
                  Explorer les offres ({openOffres.length})
                </button>
              </div>
            </div>

            <div className="grid grid-cols-3 gap-3 lg:grid-cols-1">
              <div className="rounded-2xl border border-white/10 bg-white/5 p-3.5 backdrop-blur-sm">
                <p className="font-mono text-xl font-bold text-cyan-300">{posts.length}</p>
                <p className="text-xs text-slate-300">Publications actives</p>
              </div>
              <div className="rounded-2xl border border-white/10 bg-white/5 p-3.5 backdrop-blur-sm">
                <p className="font-mono text-xl font-bold text-emerald-300">{openOffres.length}</p>
                <p className="text-xs text-slate-300">Offres IT ouvertes</p>
              </div>
              <div className="rounded-2xl border border-white/10 bg-white/5 p-3.5 backdrop-blur-sm">
                <p className="font-mono text-xl font-bold text-indigo-300">{salons.length}</p>
                <p className="text-xs text-slate-300">Salons & Assistant IA</p>
              </div>
            </div>
          </div>
        </section>
      )}

      <div className="grid gap-6 lg:grid-cols-12">
        {/* Colonne gauche : Profil développeur enrichi & Filtres */}
        <aside className="space-y-4 lg:col-span-3">
          {user ? (
            <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
              <div className="tech-grid-bg h-16 bg-slate-900" />
              <div className="-mt-6 px-5 pb-5">
                <Avatar name={user.nom} role={user.role} size="lg" />
                <div className="mt-3">
                  <h3 className="text-base font-bold text-slate-900 dark:text-white">{user.nom}</h3>
                  {profile?.titreProfil && (
                    <p className="mt-0.5 text-xs font-medium text-slate-600 dark:text-slate-300">
                      {profile.titreProfil}
                    </p>
                  )}
                  <p className="mb-2 mt-0.5 truncate font-mono text-[11px] text-slate-500 dark:text-slate-400">
                    {user.email}
                  </p>
                  <RoleBadge role={user.role} />
                </div>

                {skillsList.length > 0 && (
                  <div className="mt-3 flex flex-wrap gap-1">
                    {skillsList.map((skill) => (
                      <span
                        key={skill}
                        className="rounded-md bg-slate-100 px-2 py-0.5 font-mono text-[10px] font-medium text-slate-700 dark:bg-slate-800 dark:text-slate-300"
                      >
                        {skill}
                      </span>
                    ))}
                  </div>
                )}

                {(profile?.githubUrl || profile?.linkedinUrl) && (
                  <div className="mt-3 flex items-center gap-2 text-xs">
                    {profile.githubUrl && (
                      <a
                        href={profile.githubUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2 py-1 text-[11px] font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300"
                      >
                        <Github className="h-3 w-3" /> GitHub
                      </a>
                    )}
                    {profile.linkedinUrl && (
                      <a
                        href={profile.linkedinUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2 py-1 text-[11px] font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300"
                      >
                        <Linkedin className="h-3 w-3 text-blue-600" /> LinkedIn
                      </a>
                    )}
                  </div>
                )}

                <div className="mt-4 space-y-1.5 border-t border-slate-100 pt-3 text-xs dark:border-slate-800">
                  <button
                    onClick={onOpenProfile}
                    className="flex w-full items-center justify-between rounded-lg px-2.5 py-2 font-medium text-slate-700 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800"
                  >
                    <span className="flex items-center gap-2">
                      <UserCheck className="h-3.5 w-3.5 text-emsi-500" />
                      Compléter profil & portfolio
                    </span>
                    <ArrowRight className="h-3.5 w-3.5 text-slate-400" />
                  </button>
                  <button
                    onClick={() => onNavigate('offres')}
                    className="flex w-full items-center justify-between rounded-lg px-2.5 py-2 font-medium text-slate-700 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800"
                  >
                    <span className="flex items-center gap-2">
                      <Briefcase className="h-3.5 w-3.5 text-emerald-500" />
                      {user.role === 'CANDIDAT' ? 'Mes candidatures & Matching' : 'Dashboard Recruteur & Talents'}
                    </span>
                    <ArrowRight className="h-3.5 w-3.5 text-slate-400" />
                  </button>
                  <button
                    onClick={() => onNavigate('salons')}
                    className="flex w-full items-center justify-between rounded-lg px-2.5 py-2 font-medium text-slate-700 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800"
                  >
                    <span className="flex items-center gap-2">
                      <Bot className="h-3.5 w-3.5 text-indigo-500" />
                      Salons & Assistant IA
                    </span>
                    <ArrowRight className="h-3.5 w-3.5 text-slate-400" />
                  </button>
                </div>
              </div>
            </div>
          ) : (
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
              <p className="font-mono text-[11px] font-semibold uppercase tracking-wider text-emsi-600 dark:text-cyan-400">
                Mode Visiteur
              </p>
              <h3 className="mt-1 text-base font-bold text-slate-900 dark:text-white">
                Passez à l’action
              </h3>
              <p className="mt-1.5 text-xs leading-relaxed text-slate-600 dark:text-slate-400">
                Créez votre profil développeur ou recruteur pour activer le matching IA, déposer un CV PDF ou rejoindre les salons.
              </p>
              <button
                onClick={onRequireAuth}
                className="mt-4 w-full rounded-xl bg-emsi-600 py-2 text-xs font-semibold text-white hover:bg-emsi-700"
              >
                Connexion / Inscription
              </button>
            </div>
          )}

          {/* Filtres du fil */}
          <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <p className="mb-2.5 font-mono text-[11px] font-semibold uppercase tracking-wider text-slate-400">
              Filtrer le flux
            </p>
            <div className="space-y-1 text-xs font-medium">
              <button
                onClick={() => setFilter('ALL')}
                className={`flex w-full items-center justify-between rounded-xl px-3 py-2 transition ${
                  filter === 'ALL'
                    ? 'bg-emsi-50 font-semibold text-emsi-700 dark:bg-emsi-500/15 dark:text-blue-300'
                    : 'text-slate-600 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800'
                }`}
              >
                <span>Toutes les publications</span>
                <span className="font-mono">{posts.length}</span>
              </button>
              <button
                onClick={() => setFilter('DISCUSSED')}
                className={`flex w-full items-center justify-between rounded-xl px-3 py-2 transition ${
                  filter === 'DISCUSSED'
                    ? 'bg-emsi-50 font-semibold text-emsi-700 dark:bg-emsi-500/15 dark:text-blue-300'
                    : 'text-slate-600 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800'
                }`}
              >
                <span>Les plus commentées</span>
                <span className="font-mono">{posts.filter((p) => p.commentaires.length > 0).length}</span>
              </button>
              {user && (
                <button
                  onClick={() => setFilter('MINE')}
                  className={`flex w-full items-center justify-between rounded-xl px-3 py-2 transition ${
                    filter === 'MINE'
                      ? 'bg-emsi-50 font-semibold text-emsi-700 dark:bg-emsi-500/15 dark:text-blue-300'
                      : 'text-slate-600 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800'
                  }`}
                >
                  <span>Mes publications</span>
                  <span className="font-mono">{posts.filter((p) => p.auteurId === user.userId).length}</span>
                </button>
              )}
            </div>
          </div>
        </aside>

        {/* Colonne centrale : Composer + Fil */}
        <section className="space-y-4 lg:col-span-6">
          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <form onSubmit={handlePublish} className="space-y-3">
              <div className="flex items-start gap-3">
                <Avatar name={user?.nom || 'Visiteur'} role={user?.role} />
                <textarea
                  rows={3}
                  value={contenu}
                  onChange={(e) => setContenu(e.target.value)}
                  placeholder={
                    user
                      ? `Quoi de neuf côté tech, ${user.nom.split(' ')[0]} ? Partagez une architecture, un retour PFA ou une ressource...`
                      : 'Connectez-vous pour publier un retour technique dans le réseau...'
                  }
                  className="w-full rounded-xl border border-slate-200 bg-slate-50 p-3 text-sm text-slate-900 transition focus:border-emsi-600 focus:bg-white focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-white"
                />
              </div>

              <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                <div className="flex flex-wrap items-center gap-1.5">
                  {TECH_TAGS.map((tag) => (
                    <button
                      key={tag}
                      type="button"
                      onClick={() => appendTag(tag)}
                      className="inline-flex items-center gap-0.5 rounded-lg border border-slate-200 bg-slate-50 px-2 py-1 font-mono text-[11px] text-slate-600 hover:border-emsi-300 hover:text-emsi-600 dark:border-slate-800 dark:bg-slate-950 dark:text-slate-400"
                    >
                      <Hash className="h-3 w-3" />
                      {tag.slice(1)}
                    </button>
                  ))}
                </div>

                <button
                  type="submit"
                  className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-emsi-600 to-indigo-600 px-4 py-2 text-xs font-semibold text-white shadow-sm transition hover:brightness-110"
                >
                  <Send className="h-3.5 w-3.5" />
                  Publier
                </button>
              </div>
            </form>

            {feedback && (
              <div className="mt-3 rounded-xl border border-emerald-200 bg-emerald-50 px-3.5 py-2 text-xs text-emerald-700 dark:border-emerald-500/30 dark:bg-emerald-500/10 dark:text-emerald-300">
                {feedback}
              </div>
            )}
            {error && (
              <div className="mt-3 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2 text-xs text-red-700 dark:border-red-500/30 dark:bg-red-500/10 dark:text-red-300">
                {error}
              </div>
            )}
          </div>

          {filteredPosts.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center dark:border-slate-700 dark:bg-slate-900">
              <p className="text-sm font-semibold text-slate-700 dark:text-slate-300">
                Aucune publication trouvée
              </p>
              <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
                Essayez un autre filtre ou publiez le premier retour technique.
              </p>
            </div>
          ) : (
            filteredPosts.map((post) => {
              const showAllComments = expandedComments[post.id] ?? post.commentaires.length <= 2;
              const visibleComments = showAllComments ? post.commentaires : post.commentaires.slice(-2);

              return (
                <article
                  key={post.id}
                  className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:border-slate-300 dark:border-slate-800 dark:bg-slate-900 dark:hover:border-slate-700"
                >
                  <div className="mb-3 flex items-start justify-between gap-3">
                    <div className="flex items-center gap-3">
                      <Avatar name={post.auteurNom} role={post.auteurRole} />
                      <div>
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="text-sm font-bold text-slate-900 dark:text-white">{post.auteurNom}</span>
                          <RoleBadge role={post.auteurRole} />
                          {post.statut === 'SIGNALE' && (
                            <span className="rounded-md bg-amber-100 px-2 py-0.5 font-mono text-[10px] font-semibold text-amber-800 dark:bg-amber-500/20 dark:text-amber-300">
                              SIGNALÉ
                            </span>
                          )}
                        </div>
                        <p className="text-xs text-slate-500 dark:text-slate-400">
                          {relativeTime(post.datePublication)}
                        </p>
                      </div>
                    </div>

                    <button
                      onClick={() => handleReportPost(post.id)}
                      title="Signaler ce post"
                      className="inline-flex items-center gap-1 rounded-lg px-2 py-1 text-xs text-slate-400 transition hover:bg-amber-50 hover:text-amber-700 dark:hover:bg-amber-500/10 dark:hover:text-amber-300"
                    >
                      <Flag className="h-3.5 w-3.5" />
                      <span className="hidden sm:inline">Signaler</span>
                    </button>
                  </div>

                  <p className="whitespace-pre-line text-[14px] leading-relaxed text-slate-800 dark:text-slate-200">
                    {post.contenu}
                  </p>

                  <div className="mt-4 border-t border-slate-100 pt-3 dark:border-slate-800">
                    <div className="mb-2.5 flex items-center justify-between">
                      <span className="flex items-center gap-1.5 text-xs font-semibold text-slate-500 dark:text-slate-400">
                        <MessageSquare className="h-3.5 w-3.5" />
                        {post.commentaires.length} commentaire{post.commentaires.length > 1 ? 's' : ''}
                      </span>
                      {post.commentaires.length > 2 && (
                        <button
                          type="button"
                          onClick={() =>
                            setExpandedComments((prev) => ({ ...prev, [post.id]: !showAllComments }))
                          }
                          className="inline-flex items-center gap-1 text-xs font-semibold text-emsi-600 hover:underline dark:text-cyan-400"
                        >
                          {showAllComments ? (
                            <>Réduire <ChevronUp className="h-3.5 w-3.5" /></>
                          ) : (
                            <>Voir tout ({post.commentaires.length}) <ChevronDown className="h-3.5 w-3.5" /></>
                          )}
                        </button>
                      )}
                    </div>

                    {visibleComments.length > 0 && (
                      <div className="mb-3 space-y-2">
                        {visibleComments.map((c) => (
                          <div
                            key={c.id}
                            className="flex items-start justify-between gap-2 rounded-xl bg-slate-50 px-3 py-2.5 text-xs dark:bg-slate-950/70"
                          >
                            <div className="flex items-start gap-2.5">
                              <Avatar name={c.auteurNom} role={c.auteurRole} size="sm" />
                              <div>
                                <div className="flex items-center gap-2">
                                  <span className="font-semibold text-slate-900 dark:text-white">{c.auteurNom}</span>
                                  <span className="text-[11px] text-slate-400">{relativeTime(c.dateCommentaire)}</span>
                                </div>
                                <p className="mt-0.5 text-sm text-slate-700 dark:text-slate-300">{c.texte}</p>
                              </div>
                            </div>
                            <button
                              onClick={() => handleReportComment(c.id)}
                              className="rounded p-1 text-slate-400 hover:text-amber-600"
                              title="Signaler ce commentaire"
                            >
                              <Flag className="h-3 w-3" />
                            </button>
                          </div>
                        ))}
                      </div>
                    )}

                    <div className="flex gap-2">
                      <input
                        value={commentInputs[post.id] || ''}
                        onChange={(e) => setCommentInputs((prev) => ({ ...prev, [post.id]: e.target.value }))}
                        placeholder="Écrire un commentaire constructif..."
                        className="flex-1 rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs text-slate-900 focus:border-emsi-600 focus:bg-white focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-white"
                      />
                      <button
                        type="button"
                        onClick={() => handleComment(post.id)}
                        className="rounded-xl bg-slate-900 px-3.5 py-2 text-xs font-semibold text-white transition hover:bg-slate-800 dark:bg-emsi-600 dark:hover:bg-emsi-700"
                      >
                        Répondre
                      </button>
                    </div>
                  </div>
                </article>
              );
            })
          )}
        </section>

        {/* Colonne droite : Offres recommandées (IA) + Salons actifs */}
        <aside className="space-y-4 lg:col-span-3">
          <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <div className="mb-3 flex items-center justify-between">
              <h3 className="flex items-center gap-1.5 text-sm font-bold text-slate-900 dark:text-white">
                {user?.role === 'CANDIDAT' ? (
                  <>
                    <Sparkles className="h-4 w-4 text-indigo-500" />
                    Recommandées (IA)
                  </>
                ) : (
                  <>
                    <Briefcase className="h-4 w-4 text-emerald-500" />
                    Offres IT ouvertes
                  </>
                )}
              </h3>
              <button
                onClick={() => onNavigate('offres')}
                className="text-xs font-semibold text-emsi-600 hover:underline dark:text-cyan-400"
              >
                Tout voir
              </button>
            </div>

            <div className="space-y-2.5">
              {user?.role === 'CANDIDAT' && recommandations.length > 0 ? (
                recommandations.slice(0, 3).map((rec) => (
                  <button
                    key={rec.offre.id}
                    onClick={() => onNavigate('offres')}
                    className="block w-full rounded-xl border border-slate-100 bg-slate-50 p-3 text-left transition hover:border-indigo-300 hover:bg-indigo-50/40 dark:border-slate-800 dark:bg-slate-950/60 dark:hover:border-indigo-500/40"
                  >
                    <div className="mb-1 flex items-center justify-between">
                      <span className="rounded bg-emsi-50 px-1.5 py-0.5 font-mono text-[10px] font-semibold text-emsi-700 dark:bg-emsi-500/20 dark:text-blue-300">
                        {rec.offre.type}
                      </span>
                      <span className="rounded-full bg-emerald-100 px-2 py-0.5 font-mono text-[10px] font-bold text-emerald-800 dark:bg-emerald-500/20 dark:text-emerald-300">
                        {rec.matching.score}% match
                      </span>
                    </div>
                    <p className="line-clamp-2 text-xs font-bold text-slate-900 dark:text-white">{rec.offre.titre}</p>
                    <p className="mt-1 text-[11px] text-slate-500 dark:text-slate-400">
                      {rec.offre.localisation || rec.offre.auteurNom}
                    </p>
                  </button>
                ))
              ) : openOffres.length === 0 ? (
                <p className="text-xs text-slate-500">Aucune offre ouverte actuellement.</p>
              ) : (
                openOffres.map((o) => (
                  <button
                    key={o.id}
                    onClick={() => onNavigate('offres')}
                    className="block w-full rounded-xl border border-slate-100 bg-slate-50 p-3 text-left transition hover:border-emsi-200 hover:bg-emsi-50/40 dark:border-slate-800 dark:bg-slate-950/60 dark:hover:border-emsi-500/40"
                  >
                    <div className="mb-1 flex items-center justify-between">
                      <span className="rounded bg-emerald-100 px-1.5 py-0.5 font-mono text-[10px] font-semibold text-emerald-800 dark:bg-emerald-500/20 dark:text-emerald-300">
                        {o.type}
                      </span>
                      <span className="text-[11px] text-slate-400">{o.nombreCandidatures} cand.</span>
                    </div>
                    <p className="line-clamp-2 text-xs font-bold text-slate-900 dark:text-white">{o.titre}</p>
                    <p className="mt-1 text-[11px] text-slate-500 dark:text-slate-400">
                      {o.localisation || o.auteurNom}
                    </p>
                  </button>
                ))
              )}
            </div>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <div className="mb-3 flex items-center justify-between">
              <h3 className="flex items-center gap-1.5 text-sm font-bold text-slate-900 dark:text-white">
                <Users className="h-4 w-4 text-indigo-500" />
                Salons actifs
              </h3>
              <button
                onClick={() => onNavigate('salons')}
                className="text-xs font-semibold text-emsi-600 hover:underline dark:text-cyan-400"
              >
                Rejoindre
              </button>
            </div>
            <div className="space-y-2">
              {salons.slice(0, 3).map((s) => (
                <button
                  key={s.id}
                  onClick={() => onNavigate('salons')}
                  className="block w-full rounded-xl border border-slate-100 bg-slate-50 p-3 text-left transition hover:border-indigo-200 hover:bg-indigo-50/40 dark:border-slate-800 dark:bg-slate-950/60 dark:hover:border-indigo-500/40"
                >
                  <div className="flex items-center justify-between">
                    <p className="truncate text-xs font-bold text-slate-900 dark:text-white">{s.nom}</p>
                    <span className="font-mono text-[10px] text-slate-400">{s.visibilite}</span>
                  </div>
                  <p className="mt-0.5 truncate text-[11px] text-slate-500 dark:text-slate-400">{s.theme}</p>
                  <p className="mt-1 font-mono text-[10px] text-slate-400">
                    {s.nombreMembres} membre{s.nombreMembres > 1 ? 's' : ''} • {s.nombreMessages} msg
                  </p>
                </button>
              ))}
            </div>
          </div>
        </aside>
      </div>
    </div>
  );
};
