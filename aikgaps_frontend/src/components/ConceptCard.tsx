import React from 'react';

export interface Concept {
  id: string;
  topic: string;
  priority: 'HIGH' | 'MEDIUM' | 'LOW';
  status?: 'ACTIVE' | 'UNDERSTOOD';
  estimatedMinutes?: number;
  whatItIs: string;
  whyItMattersToThisProject: string;
  minimumViableUnderstanding: string[];
  architecturalConsequencesIfIgnored: string[];
  ignoreForNow: string[];
  nextConceptsIfYouContinue: string[];
  understood?: boolean;
}

interface Props {
  concept: Concept;
  onView: (concept: Concept) => void;
}

export const ConceptCard: React.FC<Props> = ({ concept, onView }) => {
  const borderClass =
    concept.priority === 'HIGH'
      ? 'glow-high'
      : concept.priority === 'MEDIUM'
      ? 'glow-medium'
      : 'glow-low';

  return (
    <div
      className={`concept-card glass-panel ${borderClass}`}
      onClick={() => onView(concept)}
      style={{ cursor: 'pointer', padding: '20px' }}
    >
      <h3 style={{ margin: '0 0 8px', color: 'var(--accent-medium)' }}>{concept.topic}</h3>
      <p style={{ margin: 0, color: 'var(--text-secondary)' }}>{concept.whatItIs}</p>
      <div style={{ display: 'flex', gap: '12px', marginTop: '12px', fontSize: '12px', color: 'var(--accent-low)' }}>
        <span>Priority: {concept.priority}</span>
        {concept.estimatedMinutes ? <span>{concept.estimatedMinutes} min</span> : null}
      </div>
    </div>
  );
};
