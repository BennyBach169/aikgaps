import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/useAuth';

export const Navbar: React.FC = () => {
  const { username, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <nav className="glass-panel" style={{
      display: 'flex',
      justifyContent: 'space-between',
      alignItems: 'center',
      padding: '16px 32px',
      margin: '20px 20px 40px 20px',
      borderRadius: '12px'
    }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
        <span style={{
          fontSize: '24px',
          fontWeight: '800',
          background: 'linear-gradient(135deg, var(--accent-medium) 0%, var(--accent-low) 100%)',
          WebkitBackgroundClip: 'text',
          WebkitTextFillColor: 'transparent',
          letterSpacing: '1px'
        }}>
          🧠 aiKgaps
        </span>
        <span style={{
          fontSize: '11px',
          letterSpacing: '2px',
          textTransform: 'uppercase',
          color: 'var(--text-secondary)',
          borderLeft: '1px solid var(--border-color)',
          paddingLeft: '10px'
        }}>
          Cognitive Sync
        </span>
      </div>

      <div style={{ display: 'flex', alignItems: 'center', gap: '24px' }}>
        <Link to="/dashboard" style={{
          color: 'var(--text-primary)',
          textDecoration: 'none',
          fontSize: '15px',
          fontWeight: '500',
          transition: 'color 0.2s'
        }} onMouseEnter={(e) => e.currentTarget.style.color = 'var(--accent-medium)'}
           onMouseLeave={(e) => e.currentTarget.style.color = 'var(--text-primary)'}>
          Dashboard
        </Link>
        
        <Link to="/archived" style={{
          color: 'var(--text-primary)',
          textDecoration: 'none',
          fontSize: '15px',
          fontWeight: '500',
          transition: 'color 0.2s'
        }} onMouseEnter={(e) => e.currentTarget.style.color = 'var(--accent-medium)'}
           onMouseLeave={(e) => e.currentTarget.style.color = 'var(--text-primary)'}>
          Archived Gaps
        </Link>

        <Link to="/upload" className="btn-primary" style={{
          padding: '8px 16px',
          fontSize: '14px',
          textDecoration: 'none'
        }}>
          + Sync Concept
        </Link>
      </div>

      <div style={{ display: 'flex', alignItems: 'center', gap: '16px' }}>
        <span style={{ color: 'var(--text-secondary)', fontSize: '14px' }}>
          User: <strong style={{ color: 'var(--text-primary)' }}>{username ?? 'Guest'}</strong>
        </span>
        <button onClick={handleLogout} className="btn-secondary" style={{
          padding: '6px 12px',
          fontSize: '13px'
        }}>
          Logout
        </button>
      </div>
    </nav>
  );
};
