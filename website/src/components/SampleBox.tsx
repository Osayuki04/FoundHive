'use client';

import { ChevronRight, Search, X } from 'lucide-react';
import { useMemo, useState } from 'react';
import { SAMPLE_INSTITUTION, SAMPLE_ITEMS, type Category } from '@/lib/sample';
import { CategoryIcon } from './CategoryIcon';

const SUGGESTIONS = ['umbrella', 'keys', 'charger'];

/** A working copy of the public box, filled with sample items, so visitors can feel the search. */
export function SampleBox() {
  const [words, setWords] = useState('');

  const results = useMemo(() => {
    const q = words.trim().toLowerCase();
    if (!q) return SAMPLE_ITEMS;
    return SAMPLE_ITEMS.filter((item) =>
      [item.name, item.category, item.where].some((field) => field.toLowerCase().includes(q)),
    );
  }, [words]);

  return (
    <div className="box">
      <div className="box__head">
        <div>
          <p className="box__place">{SAMPLE_INSTITUTION}</p>
          <p className="box__count" aria-live="polite">
            {words.trim() ? `${results.length} of ${SAMPLE_ITEMS.length} items match` : `${SAMPLE_ITEMS.length} items handed in`}
          </p>
        </div>
      </div>

      <div className="box__search">
        <Search size={18} strokeWidth={2.2} aria-hidden="true" />
        <label htmlFor="sample-search" className="visually-hidden">
          Search the sample box
        </label>
        <input
          id="sample-search"
          type="search"
          placeholder="Try “umbrella” or “keys”"
          value={words}
          onChange={(e) => setWords(e.target.value)}
          autoComplete="off"
        />
        {words ? (
          <button type="button" className="box__clear" onClick={() => setWords('')} aria-label="Clear the search">
            <X size={16} strokeWidth={2.4} aria-hidden="true" />
          </button>
        ) : null}
      </div>

      <div className="box__suggest" aria-label="Try a search">
        {SUGGESTIONS.map((word) => (
          <button key={word} type="button" className={`chip chip--dark${words === word ? ' is-on' : ''}`} onClick={() => setWords(word)}>
            {word}
          </button>
        ))}
      </div>

      <ul className="box__list">
        {results.slice(0, 4).map((item) => (
          <li key={item.id} className="box__item">
            <span className="box__icon">
              <CategoryIcon category={item.category as Category} size={18} />
            </span>
            <span className="box__text">
              <span className="box__name">{item.name}</span>
              <span className="box__meta">
                {item.where} · found {item.found}
              </span>
            </span>
            <ChevronRight className="box__chevron" size={18} strokeWidth={2.2} aria-hidden="true" />
          </li>
        ))}
        {results.length === 0 ? (
          <li className="box__empty">
            Nothing like “{words.trim()}” yet. In the app you’d report it lost, and hear if it turns up.
          </li>
        ) : null}
      </ul>
      {results.length > 4 ? <p className="box__more">and {results.length - 4} more</p> : null}
    </div>
  );
}
