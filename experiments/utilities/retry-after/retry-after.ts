// AI-assisted experiment, 2027-01-01.
// Returns null when the server delay exceeds the caller's retry budget.
export function retryDelay(header: string | null, nowMs: number, budgetMs: number): number | null {
  if (!Number.isSafeInteger(nowMs) || !Number.isSafeInteger(budgetMs) || budgetMs < 0) throw new RangeError('invalid clock or budget');
  const value = header?.trim() ?? '';
  let delay = 1000;
  if (/^[0-9]+$/.test(value)) {
    delay = Number(value) * 1000;
  } else if (/^(Mon|Tue|Wed|Thu|Fri|Sat|Sun), \d{2} (Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec) \d{4} \d{2}:\d{2}:\d{2} GMT$/.test(value)) {
    const date = Date.parse(value);
    if (Number.isFinite(date) && new Date(date).toUTCString() === value) delay = Math.max(0, date - nowMs);
  }
  return Number.isSafeInteger(delay) && delay <= budgetMs ? delay : null;
}
