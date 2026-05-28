import React, { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { deleteConcept, getConcept, patchConceptUnderstood } from '../api';
import { useAuth } from '../context/useAuth';
import type { Concept } from '../components/ConceptCard';

const priorityColor = (priority: Concept['priority']) =>
  priority === 'HIGH' ? 'var(--accent-high)' : priority === 'MEDIUM' ? 'var(--accent-medium)' : 'var(--accent-low)';

const Section = ({ title, children }: { title: string; children: React.ReactNode }) => (
  <section className="glass-panel" style={{ padding: '22px' }}>
    <h3 style={{ color: 'var(--accent-medium)', marginBottom: '12px' }}>{title}</h3>
    {children}
  </section>
);

const BulletList = ({ items }: { items: string[] }) => (
  items.length ? (
    <ul style={{ display: 'grid', gap: '10px', paddingLeft: '20px', color: 'var(--text-secondary)' }}>
      {items.map((item, index) => <li key={index}>{item}</li>)}
    </ul>
  ) : <p style={{ color: 'var(--text-secondary)' }}>No items provided.</p>
);

export const ConceptDetailPage: React.FC = () => {
  const { conceptId } = useParams();
  const { token } = useAuth();
  const navigate = useNavigate();
  const [concept, setConcept] = useState<Concept | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!token || !conceptId) return;
    let cancelled = false;
    const load = async () => {
      try {
        const data = await getConcept(conceptId, token);
        if (!cancelled) setConcept(data);
      } catch (err) {
        if (!cancelled) setError(err instanceof Error ? err.message : 'Failed to load concept');
      } finally {
        if (!cancelled) setLoading(false);
      }
    };
    load();
    return () => { cancelled = true; };
  }, [conceptId, token]);

  const markAsRead = async () => {
    if (!token || !concept) return;
    setSaving(true);
    try {
      await patchConceptUnderstood(concept.id, token);
      navigate('/archived');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to mark as read');
    } finally {
      setSaving(false);
    }
  };

  const remove = async () => {
    if (!token || !concept || !window.confirm('Delete this card permanently?')) return;
    setSaving(true);
    try {
      await deleteConcept(concept.id, token);
      navigate('/dashboard');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to delete card');
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <div className="glass-panel" style={{ padding: '30px', maxWidth: '900px', margin: '80px auto' }}>Loading card...</div>;
  if (error || !concept) return <div className="glass-panel" style={{ padding: '30px', maxWidth: '900px', margin: '80px auto', color: 'var(--accent-high)' }}>{error || 'Card not found'}</div>;

  return (
    <main style={{ maxWidth: '1050px', margin: '80px auto', padding: '0 20px', display: 'grid', gap: '24px' }}>
      <button className="btn-secondary" onClick={() => navigate(-1)} style={{ width: 'fit-content' }}>← Back</button>
      <header className="glass-panel" style={{ padding: '34px', display: 'grid', gap: '18px' }}>
        <div style={{ display: 'flex', gap: '12px', flexWrap: 'wrap' }}>
          <span style={{ color: priorityColor(concept.priority), fontWeight: 800 }}>{concept.priority}</span>
          {concept.estimatedMinutes ? <span style={{ color: 'var(--text-secondary)' }}>{concept.estimatedMinutes} min read</span> : null}
          {concept.understood ? <span style={{ color: 'var(--accent-success)' }}>Read</span> : null}
        </div>
        <h1 style={{ fontSize: '40px', lineHeight: 1.05 }}>{concept.topic}</h1>
        <p style={{ color: 'var(--text-secondary)', fontSize: '18px' }}>{concept.whatItIs}</p>
        <div style={{ display: 'flex', gap: '12px', flexWrap: 'wrap' }}>
          {!concept.understood && <button className="btn-primary" onClick={markAsRead} disabled={saving}>{saving ? 'Saving...' : 'Mark as Read'}</button>}
          <button className="btn-secondary" onClick={remove} disabled={saving} style={{ borderColor: 'rgba(244, 63, 94, 0.45)', color: 'var(--accent-high)' }}>Delete Card</button>
        </div>
      </header>

      <Section title="Why it matters to this project"><p style={{ color: 'var(--text-secondary)' }}>{concept.whyItMattersToThisProject || 'No project-specific reason provided.'}</p></Section>
      <Section title="Minimum viable understanding"><BulletList items={concept.minimumViableUnderstanding} /></Section>
      <Section title="Architectural consequences if ignored"><BulletList items={concept.architecturalConsequencesIfIgnored} /></Section>
      <Section title="Ignore for now"><BulletList items={concept.ignoreForNow} /></Section>
      <Section title="Next concepts if you continue"><BulletList items={concept.nextConceptsIfYouContinue} /></Section>
    </main>
  );
};