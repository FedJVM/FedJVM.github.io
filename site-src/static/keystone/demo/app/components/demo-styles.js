import { css } from "/site/vendor/lit-core-3.2.1.min.js";

export const demoStyles = css`
  :host { display: block; color: var(--text); font: 16px/1.6 var(--sans); }
  * { box-sizing: border-box; }
  h2 { margin: 0 0 8px; font-size: clamp(1.45rem, 3vw, 1.9rem); letter-spacing: -0.02em; line-height: 1.2; }
  h3 { margin: 0; font-size: 1.05rem; line-height: 1.3; }
  p { margin: 0 0 12px; }
  code { padding: 0.05em 0.35em; border-radius: 5px; background: var(--surface-raised); font: 0.85em var(--mono); overflow-wrap: anywhere; }
  .eyebrow { margin: 0 0 6px; color: var(--accent); font: 650 0.78rem var(--mono); letter-spacing: 0.08em; text-transform: uppercase; }
  .story { max-width: 62ch; color: var(--muted); font-size: 1.02rem; }
  .story strong { color: var(--text); }

  .beats { display: grid; gap: 14px; margin-top: 22px; }
  .beat { position: relative; padding: 18px 20px 18px 66px; border: 1px solid var(--line); border-radius: 14px; background: var(--surface); }
  .beat::before { content: attr(data-step); position: absolute; left: 18px; top: 18px; display: grid; place-items: center; width: 32px; height: 32px; border-radius: 50%; background: var(--surface-raised); color: var(--muted); font: 700 0.9rem var(--mono); }
  .beat.is-current { border-color: var(--java-orange); box-shadow: 0 10px 30px -22px rgb(231 111 0 / 0.9); }
  .beat.is-current::before { background: var(--java-orange); color: #fff; }
  .beat.is-done::before { content: "✓"; background: var(--success-soft); color: var(--success); }
  .beat.is-locked { opacity: 0.55; }
  .beat-head { display: flex; flex-wrap: wrap; align-items: center; gap: 8px 12px; margin-bottom: 6px; }
  .beat p { color: var(--muted); }
  .beat p:last-child { margin-bottom: 0; }

  .who { display: inline-flex; align-items: center; gap: 8px; font-weight: 650; }
  .avatar { display: inline-grid; place-items: center; width: 28px; height: 28px; flex: none; border-radius: 50%; background: var(--role-color, var(--navy)); color: #fff; font: 700 0.72rem var(--sans); }
  .avatar.is-large { width: 40px; height: 40px; font-size: 0.9rem; }

  .actions { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; margin-top: 12px; }
  button { display: inline-flex; align-items: center; gap: 8px; padding: 9px 18px; border: 0; border-radius: 999px; background: var(--java-orange); color: #fff; font: 650 0.95rem var(--sans); cursor: pointer; box-shadow: 0 6px 16px -10px rgb(231 111 0 / 0.9); }
  button:hover:not(:disabled) { background: #f57f10; }
  button:focus-visible { outline: 3px solid var(--java-blue); outline-offset: 2px; }
  button:disabled { opacity: 0.4; cursor: not-allowed; box-shadow: none; }
  button.secondary { background: transparent; color: var(--text); box-shadow: inset 0 0 0 1.5px var(--line); }
  button.secondary:hover:not(:disabled) { background: var(--surface-raised); }
  button.danger { background: var(--danger); box-shadow: none; color: #fff; }
  button.danger:hover:not(:disabled) { background: color-mix(in srgb, var(--danger) 85%, #000); }
  button.quiet { padding: 6px 12px; background: var(--surface-raised); color: var(--text); box-shadow: none; font-size: 0.85rem; }
  .working { display: inline-flex; align-items: center; gap: 8px; color: var(--muted); font-size: 0.9rem; }
  .working::before { content: ""; width: 14px; height: 14px; border: 2px solid var(--line); border-top-color: var(--java-orange); border-radius: 50%; animation: spin 0.8s linear infinite; }
  @keyframes spin { to { transform: rotate(360deg); } }
  @media (prefers-reduced-motion: reduce) { .working::before { animation: none; } }

  input[type="color"] { width: 44px; height: 34px; padding: 2px; border: 1px solid var(--line); border-radius: 8px; background: var(--surface); cursor: pointer; }
  input[type="range"] { accent-color: var(--java-orange); }
  label { display: inline-flex; align-items: center; gap: 8px; color: var(--muted); font-size: 0.92rem; }

  .result { margin-top: 14px; padding: 14px 16px; border-radius: 12px; background: var(--surface-raised); }
  .result > :last-child { margin-bottom: 0; }
  .result-title { margin: 0 0 8px; color: var(--muted); font: 650 0.75rem var(--mono); letter-spacing: 0.08em; text-transform: uppercase; }
  .facts { display: grid; grid-template-columns: repeat(auto-fill, minmax(150px, 1fr)); gap: 10px; margin: 0; }
  .fact { padding: 10px 12px; border-radius: 10px; background: var(--surface); }
  .fact dt { color: var(--muted); font-size: 0.78rem; }
  .fact dd { margin: 2px 0 0; font-weight: 700; }
  .fact small { display: block; color: var(--muted); font-weight: 400; font-size: 0.78rem; }

  .pipeline { display: flex; flex-wrap: wrap; gap: 6px; margin: 0; padding: 0; list-style: none; }
  .pipeline li { display: inline-flex; align-items: center; gap: 6px; padding: 6px 12px; border-radius: 999px; background: var(--surface); color: var(--muted); font: 600 0.82rem var(--sans); }
  .pipeline li.is-reached { background: var(--success-soft); color: var(--success); }
  .pipeline li + li::before { content: "→"; margin-right: 4px; color: var(--muted); }

  .files { display: grid; gap: 6px; margin: 0; padding: 0; list-style: none; }
  .files li { display: flex; flex-wrap: wrap; align-items: center; gap: 8px 12px; padding: 8px 12px; border-radius: 10px; background: var(--surface); font-size: 0.92rem; }
  .files .size { margin-left: auto; color: var(--muted); font: 0.8rem var(--mono); }

  .pill { display: inline-flex; align-items: center; gap: 5px; padding: 2px 10px; border-radius: 999px; background: var(--surface-raised); font: 650 0.78rem var(--sans); white-space: nowrap; }
  .pill.good { background: var(--success-soft); color: var(--success); }
  .pill.bad { background: var(--danger-soft); color: var(--danger); }
  .pill.warn { background: var(--warn-soft); color: var(--warn); }

  .refusal { margin-top: 12px; padding: 12px 14px; border: 1px solid color-mix(in srgb, var(--danger) 35%, transparent); border-left: 4px solid var(--danger); border-radius: 0 10px 10px 0; background: var(--danger-soft); }
  .refusal strong { color: var(--danger); }
  .refusal p { margin: 4px 0 0; color: var(--text); }
  .refusal .technical { color: var(--muted); font-size: 0.82rem; }

  .note { margin-top: 12px; padding: 10px 14px; border-left: 4px solid var(--java-blue); border-radius: 0 10px 10px 0; background: var(--blue-soft); font-size: 0.93rem; }
  .note.success { border-left-color: var(--success); background: var(--success-soft); }

  details.tech { margin-top: 12px; border: 1px solid var(--line); border-radius: 10px; background: var(--surface); font-size: 0.9rem; }
  details.tech summary { padding: 8px 12px; color: var(--link); font-weight: 650; cursor: pointer; }
  details.tech > div { padding: 0 14px 12px; color: var(--muted); }
  details.tech pre { margin: 8px 0 0; padding: 10px; overflow-x: auto; border-radius: 8px; background: var(--surface-raised); color: var(--text); font: 0.78rem/1.5 var(--mono); }

  .locked-message { margin-top: 18px; padding: 16px; border: 1px dashed var(--line); border-radius: 12px; color: var(--muted); }
  .next { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px; margin-top: 22px; padding: 16px 18px; border-radius: 14px; background: var(--success-soft); }
  .next p { margin: 0; color: var(--text); font-weight: 600; }
`;
