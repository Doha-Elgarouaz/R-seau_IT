import React from 'react';
import { RoleUtilisateur } from '../types';

export function getInitials(name: string): string {
  const parts = name.trim().split(/\s+/);
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

export function relativeTime(dateStr: string): string {
  const diffMs = Date.now() - new Date(dateStr).getTime();
  const min = Math.floor(diffMs / 60000);
  if (min < 1) return "à l'instant";
  if (min < 60) return `il y a ${min} min`;
  const hours = Math.floor(min / 60);
  if (hours < 24) return `il y a ${hours} h`;
  const days = Math.floor(hours / 24);
  if (days < 7) return `il y a ${days} j`;
  return new Date(dateStr).toLocaleDateString('fr-FR');
}

export const Avatar: React.FC<{
  name: string;
  role?: RoleUtilisateur;
  size?: 'sm' | 'md' | 'lg';
}> = ({ name, role = 'CANDIDAT', size = 'md' }) => {
  const gradient =
    role === 'RESP_ENTREPRISE'
      ? 'from-emerald-500 to-teal-600'
      : role === 'ADMIN'
        ? 'from-rose-500 to-amber-500'
        : 'from-emsi-600 to-cyan-500';

  const sizeClass =
    size === 'sm'
      ? 'h-7 w-7 text-[11px]'
      : size === 'lg'
        ? 'h-12 w-12 text-base'
        : 'h-9 w-9 text-xs';

  return (
    <div
      className={`flex shrink-0 items-center justify-center rounded-xl bg-gradient-to-br ${gradient} font-mono font-bold text-white shadow-sm ${sizeClass}`}
    >
      {getInitials(name)}
    </div>
  );
};

export const RoleBadge: React.FC<{ role: RoleUtilisateur }> = ({ role }) => {
  const styles: Record<RoleUtilisateur, string> = {
    CANDIDAT: 'border-blue-200/80 bg-blue-50 text-blue-700 dark:border-blue-500/30 dark:bg-blue-500/10 dark:text-blue-300',
    RESP_ENTREPRISE: 'border-emerald-200/80 bg-emerald-50 text-emerald-700 dark:border-emerald-500/30 dark:bg-emerald-500/10 dark:text-emerald-300',
    ADMIN: 'border-rose-200/80 bg-rose-50 text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/10 dark:text-rose-300',
  };

  const labels: Record<RoleUtilisateur, string> = {
    CANDIDAT: 'CANDIDAT',
    RESP_ENTREPRISE: 'ENTREPRISE',
    ADMIN: 'ADMIN',
  };

  return (
    <span className={`inline-flex items-center rounded-md border px-2 py-0.5 font-mono text-[10px] font-semibold tracking-tight ${styles[role]}`}>
      {labels[role]}
    </span>
  );
};
