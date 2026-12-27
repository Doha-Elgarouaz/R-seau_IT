import { useEffect, useState } from 'react';
import {
  Bell,
  Briefcase,
  CalendarDays,
  CheckCheck,
  LogIn,
  LogOut,
  MessageSquare,
  Moon,
  Newspaper,
  Search,
  ShieldAlert,
  Sun,
  User,
} from 'lucide-react';
import { api } from './api';
import { AuthModal } from './components/AuthModal';
import { EvenementsView } from './components/EvenementsView';
import { FeedView } from './components/FeedView';
import { ModerationView } from './components/ModerationView';
import { OffresView } from './components/OffresView';
import { ProfileModal } from './components/ProfileModal';
import { SalonsView } from './components/SalonsView';
import { Avatar } from './components/ui';
import { AuthUser, NotificationItem } from './types';

type Tab = 'feed' | 'offres' | 'salons' | 'evenements' | 'moderation';

export function App() {
  const [user, setUser] = useState<AuthUser | null>(() => {
    const saved = localStorage.getItem('itnetwork_user');
    return saved ? JSON.parse(saved) : null;
  });
  const [darkMode, setDarkMode] = useState<boolean>(() => localStorage.getItem('itnetwork_dark') === 'true');
  const [tab, setTab] = useState<Tab>('feed');
  const [searchQuery, setSearchQuery] = useState('');
  const [showAuth, setShowAuth] = useState(false);
  const [showProfile, setShowProfile] = useState(false);
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [showNotifs, setShowNotifs] = useState(false);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', darkMode);
    localStorage.setItem('itnetwork_dark', String(darkMode));
  }, [darkMode]);

  useEffect(() => {
    const onUnauthorized = () => {
      localStorage.removeItem('itnetwork_user');
      setUser(null);
      setTab('feed');
      setShowAuth(true);
    };
    window.addEventListener('itnetwork:unauthorized', onUnauthorized);
    return () => window.removeEventListener('itnetwork:unauthorized', onUnauthorized);
  }, []);

  useEffect(() => {
    if (user) {
      api.getNotifications(user.token).then(setNotifications).catch(() => {});
    } else {
      setNotifications([]);
    }
  }, [user, tab]);

  // Connexion WebSocket temps réel pour notifications & messages de chat
  useEffect(() => {
    if (!user) return;
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const wsUrl = `${protocol}//${window.location.host}/ws/events?token=${encodeURIComponent(user.token)}`;
    let ws: WebSocket | null = null;
    try {
      ws = new WebSocket(wsUrl);
      (window as unknown as { __itnetWs?: WebSocket }).__itnetWs = ws;
      ws.onmessage = (event) => {
        try {
          const data = JSON.parse(event.data);
          if (data.type === 'NOTIFICATION' && data.payload) {
            setNotifications((prev) => [data.payload as NotificationItem, ...prev]);
          } else if (data.type === 'CHAT_MESSAGE') {
            window.dispatchEvent(new CustomEvent('itnetwork:chat_message', { detail: data }));
          }
        } catch {
          // ignore malformed frame
        }
      };
    } catch {
      // ignore ws init failure
    }
    return () => {
      if (ws) ws.close();
      delete (window as unknown as { __itnetWs?: WebSocket }).__itnetWs;
    };
  }, [user]);

  const handleAuthSuccess = (authUser: AuthUser) => {
    localStorage.setItem('itnetwork_user', JSON.stringify(authUser));
    setUser(authUser);
    setShowAuth(false);
  };

  const handleProfileUpdated = (newNom: string) => {
    if (!user) return;
    const updated = { ...user, nom: newNom };
    localStorage.setItem('itnetwork_user', JSON.stringify(updated));
    setUser(updated);
  };

  const handleMarkAllRead = async () => {
    if (!user) return;
    try {
      await api.markNotificationsRead(user.token);
      setNotifications((prev) => prev.map((n) => ({ ...n, lue: true })));
    } catch {
      // ignore
    }
  };

  const handleLogout = () => {
    localStorage.removeItem('itnetwork_user');
    setUser(null);
    setShowNotifs(false);
    if (tab === 'moderation') setTab('feed');
  };

  const unreadCount = notifications.filter((n) => !n.lue).length;

  return (
    <div className="min-h-screen bg-[#F5F7FB] text-slate-900 transition-colors dark:bg-[#090D16] dark:text-slate-100">
      <header className="sticky top-0 z-40 border-b border-slate-200/80 bg-white/85 backdrop-blur-md dark:border-slate-800/80 dark:bg-slate-950/85">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-3 px-4 py-2.5">
          {/* Brand */}
          <button
            onClick={() => setTab('feed')}
            className="flex items-center gap-2.5 text-left"
          >
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-emsi-600 via-indigo-600 to-cyan-500 text-white shadow-md shadow-emsi-600/20">
              <svg className="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2">
                <path d="M12 3L4 7.5v9L12 21l8-4.5v-9L12 3z" />
                <path d="M8.5 10.5L12 12.5l3.5-2" />
                <path d="M12 12.5V17" />
              </svg>
            </div>
            <div>
              <div className="flex items-center gap-1.5">
                <span className="text-base font-extrabold tracking-tight text-slate-900 dark:text-white">
                  IT-Network
                </span>
                <span className="rounded bg-emsi-50 px-1.5 py-0.5 font-mono text-[10px] font-bold text-emsi-700 dark:bg-emsi-500/20 dark:text-cyan-300">
                  IT
                </span>
              </div>
              <p className="text-[11px] font-medium text-slate-500 dark:text-slate-400">
                Communauté • Offres • Salons IA
              </p>
            </div>
          </button>

          {/* Search */}
          <div className="relative hidden w-64 xl:block">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-slate-400" />
            <input
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Rechercher posts, offres, salons..."
              className="w-full rounded-xl border border-slate-200 bg-slate-50 py-1.5 pl-8 pr-3 text-xs text-slate-900 focus:border-emsi-600 focus:bg-white focus:outline-none dark:border-slate-800 dark:bg-slate-900 dark:text-white"
            />
          </div>

          {/* Navigation */}
          <nav className="flex flex-wrap items-center gap-1 rounded-xl bg-slate-100/80 p-1 dark:bg-slate-900">
            <button
              onClick={() => setTab('feed')}
              className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                tab === 'feed'
                  ? 'bg-white text-emsi-600 shadow-sm dark:bg-slate-800 dark:text-white'
                  : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white'
              }`}
            >
              <Newspaper className="h-3.5 w-3.5" /> Fil public
            </button>
            <button
              onClick={() => setTab('offres')}
              className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                tab === 'offres'
                  ? 'bg-white text-emsi-600 shadow-sm dark:bg-slate-800 dark:text-white'
                  : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white'
              }`}
            >
              <Briefcase className="h-3.5 w-3.5" /> Offres & Candidatures
            </button>
            <button
              onClick={() => setTab('salons')}
              className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                tab === 'salons'
                  ? 'bg-white text-emsi-600 shadow-sm dark:bg-slate-800 dark:text-white'
                  : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white'
              }`}
            >
              <MessageSquare className="h-3.5 w-3.5" /> Salons & IA
            </button>
            <button
              onClick={() => setTab('evenements')}
              className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                tab === 'evenements'
                  ? 'bg-white text-emsi-600 shadow-sm dark:bg-slate-800 dark:text-white'
                  : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white'
              }`}
            >
              <CalendarDays className="h-3.5 w-3.5" /> Événements
            </button>
            {user?.role === 'ADMIN' && (
              <button
                onClick={() => setTab('moderation')}
                className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                  tab === 'moderation'
                    ? 'bg-rose-600 text-white shadow-sm'
                    : 'text-rose-600 hover:bg-rose-50 dark:text-rose-400 dark:hover:bg-rose-500/10'
                }`}
              >
                <ShieldAlert className="h-3.5 w-3.5" /> Modération
              </button>
            )}
          </nav>

          {/* Actions droite */}
          <div className="flex items-center gap-2">
            <button
              onClick={() => setDarkMode(!darkMode)}
              title={darkMode ? 'Mode clair' : 'Mode sombre'}
              className="rounded-xl border border-slate-200 p-2 text-slate-600 transition hover:bg-slate-100 dark:border-slate-800 dark:text-slate-300 dark:hover:bg-slate-800"
            >
              {darkMode ? <Sun className="h-4 w-4 text-amber-400" /> : <Moon className="h-4 w-4" />}
            </button>

            {user ? (
              <>
                <div className="relative">
                  <button
                    onClick={() => setShowNotifs(!showNotifs)}
                    className="relative rounded-xl border border-slate-200 p-2 text-slate-600 hover:bg-slate-100 dark:border-slate-800 dark:text-slate-300 dark:hover:bg-slate-800"
                    title="Notifications"
                  >
                    <Bell className="h-4 w-4" />
                    {unreadCount > 0 && (
                      <span className="absolute -right-1 -top-1 flex h-4 w-4 items-center justify-center rounded-full bg-rose-600 font-mono text-[10px] font-bold text-white">
                        {unreadCount}
                      </span>
                    )}
                  </button>
                  {showNotifs && (
                    <div className="absolute right-0 mt-2 w-80 rounded-2xl border border-slate-200 bg-white p-3.5 shadow-xl dark:border-slate-800 dark:bg-slate-900">
                      <div className="mb-2.5 flex items-center justify-between">
                        <p className="text-xs font-bold text-slate-800 dark:text-white">
                          Notifications ({unreadCount} non lue{unreadCount > 1 ? 's' : ''})
                        </p>
                        {unreadCount > 0 && (
                          <button
                            onClick={handleMarkAllRead}
                            className="inline-flex items-center gap-1 text-[11px] font-semibold text-emsi-600 hover:underline dark:text-cyan-400"
                          >
                            <CheckCheck className="h-3 w-3" /> Tout lire
                          </button>
                        )}
                      </div>
                      {notifications.length === 0 ? (
                        <p className="py-3 text-center text-xs text-slate-500">Aucune notification.</p>
                      ) : (
                        <div className="max-h-60 space-y-2 overflow-y-auto">
                          {notifications.map((n) => (
                            <div
                              key={n.id}
                              className={`rounded-xl p-2.5 text-xs ${
                                n.lue
                                  ? 'bg-slate-50 text-slate-600 dark:bg-slate-950/60 dark:text-slate-400'
                                  : 'border border-emsi-200 bg-emsi-50/70 font-medium text-slate-800 dark:border-emsi-500/30 dark:bg-emsi-500/10 dark:text-slate-100'
                              }`}
                            >
                              {n.contenu}
                            </div>
                          ))}
                        </div>
                      )}
                    </div>
                  )}
                </div>

                <button
                  onClick={() => setShowProfile(true)}
                  className="flex items-center gap-2 rounded-xl border border-slate-200 bg-slate-50 px-2.5 py-1.5 transition hover:border-emsi-300 dark:border-slate-800 dark:bg-slate-900"
                  title="Mon profil"
                >
                  <Avatar name={user.nom} role={user.role} size="sm" />
                  <div className="hidden text-left sm:block">
                    <p className="text-xs font-bold leading-none text-slate-900 dark:text-white">{user.nom}</p>
                    <p className="mt-0.5 font-mono text-[10px] font-semibold text-emsi-600 dark:text-cyan-400">{user.role}</p>
                  </div>
                  <User className="h-3.5 w-3.5 text-slate-400 sm:hidden" />
                </button>

                <button
                  onClick={handleLogout}
                  title="Se déconnecter"
                  className="inline-flex items-center gap-1 rounded-xl border border-slate-200 px-2.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-100 dark:border-slate-800 dark:text-slate-300 dark:hover:bg-slate-800"
                >
                  <LogOut className="h-3.5 w-3.5" />
                </button>
              </>
            ) : (
              <button
                onClick={() => setShowAuth(true)}
                className="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-emsi-600 to-indigo-600 px-3.5 py-2 text-xs font-semibold text-white shadow-sm transition hover:brightness-110"
              >
                <LogIn className="h-3.5 w-3.5" /> Connexion
              </button>
            )}
          </div>
        </div>
      </header>

      <main className="px-4 py-6">
        {tab === 'feed' && (
          <FeedView
            user={user}
            searchQuery={searchQuery}
            onRequireAuth={() => setShowAuth(true)}
            onNavigate={setTab}
            onOpenProfile={() => setShowProfile(true)}
          />
        )}
        {tab === 'offres' && (
          <OffresView
            user={user}
            searchQuery={searchQuery}
            onRequireAuth={() => setShowAuth(true)}
          />
        )}
        {tab === 'salons' && (
          <SalonsView
            user={user}
            searchQuery={searchQuery}
            onRequireAuth={() => setShowAuth(true)}
          />
        )}
        {tab === 'evenements' && (
          <EvenementsView
            user={user}
            searchQuery={searchQuery}
            onRequireAuth={() => setShowAuth(true)}
          />
        )}
        {tab === 'moderation' && user?.role === 'ADMIN' && <ModerationView user={user} />}
      </main>

      {showAuth && <AuthModal onClose={() => setShowAuth(false)} onSuccess={handleAuthSuccess} />}
      {showProfile && user && (
        <ProfileModal
          user={user}
          onClose={() => setShowProfile(false)}
          onUpdated={handleProfileUpdated}
        />
      )}
    </div>
  );
}

export default App;
