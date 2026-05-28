import React from 'react';

interface Props {
  selected: ('HIGH' | 'MEDIUM' | 'LOW')[];
  onChange: (newSelection: ('HIGH' | 'MEDIUM' | 'LOW')[]) => void;
}

export const FilterToggle: React.FC<Props> = ({ selected, onChange }) => {
  const priorities: ('HIGH' | 'MEDIUM' | 'LOW')[] = ['HIGH', 'MEDIUM', 'LOW'];

  const toggle = (priority: 'HIGH' | 'MEDIUM' | 'LOW') => {
    if (selected.includes(priority)) {
      onChange(selected.filter(p => p !== priority));
    } else {
      onChange([...selected, priority]);
    }
  };

  return (
    <div className="filter-toggle">
      {priorities.map(p => (
        <button
          key={p}
          className={selected.includes(p) ? 'active' : ''}
          onClick={() => toggle(p)}
        >
          {p}
        </button>
      ))}
    </div>
  );
};
