import QRCode from 'qrcode';

/**
 * A real, scannable QR code drawn as halftone dots: the app's dot motif doing a job.
 * The three corner finder squares stay solid so every phone camera still locks on.
 */
export function HalftoneQr({ value, size = 200, dot = 'var(--night)', label }: { value: string; size?: number; dot?: string; label: string }) {
  const qr = QRCode.create(value, { errorCorrectionLevel: 'M' });
  const count = qr.modules.size;
  const cells: React.ReactNode[] = [];
  const inFinder = (x: number, y: number) =>
    (x < 7 && y < 7) || (x >= count - 7 && y < 7) || (x < 7 && y >= count - 7);

  for (let y = 0; y < count; y++) {
    for (let x = 0; x < count; x++) {
      if (inFinder(x, y) || !qr.modules.get(x, y)) continue;
      cells.push(<circle key={`${x}-${y}`} cx={x + 0.5} cy={y + 0.5} r={0.46} />);
    }
  }

  const finder = (x: number, y: number) => (
    <g key={`f-${x}-${y}`}>
      <rect x={x + 0.5} y={y + 0.5} width={6} height={6} rx={1.6} fill="none" stroke={dot} strokeWidth={1} />
      <rect x={x + 2} y={y + 2} width={3} height={3} rx={0.9} fill={dot} />
    </g>
  );

  return (
    <svg
      viewBox={`-2 -2 ${count + 4} ${count + 4}`}
      width={size}
      height={size}
      role="img"
      aria-label={label}
      shapeRendering="geometricPrecision"
    >
      <rect x={-2} y={-2} width={count + 4} height={count + 4} rx={3} fill="var(--paper)" />
      <g fill={dot}>{cells}</g>
      {finder(0, 0)}
      {finder(count - 7, 0)}
      {finder(0, count - 7)}
    </svg>
  );
}
