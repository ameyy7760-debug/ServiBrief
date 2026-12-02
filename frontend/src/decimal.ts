export function moneyToMinorUnits(value: string | number): bigint | null {
  const raw = String(value).trim()
  if (!/^\d+(?:\.\d{1,2})?$/.test(raw)) return null
  const [whole, fraction = ''] = raw.split('.')
  return BigInt(whole) * 100n + BigInt(fraction.padEnd(2, '0') || '0')
}

export function canonicalMoney(value: string): string | null {
  const units = moneyToMinorUnits(value)
  if (units === null) return null
  return `${units / 100n}.${String(units % 100n).padStart(2, '0')}`
}

export function compareMoney(left: string | number, right: string | number): number | null {
  const leftUnits = moneyToMinorUnits(left)
  const rightUnits = moneyToMinorUnits(right)
  if (leftUnits === null || rightUnits === null) return null
  return leftUnits < rightUnits ? -1 : leftUnits > rightUnits ? 1 : 0
}

function parseUnsignedDecimal(value: string | number): { digits: bigint; scale: number } | null {
  const raw = String(value).trim()
  if (!/^\d+(?:\.\d+)?$/.test(raw)) return null
  const [whole, fraction = ''] = raw.split('.')
  return { digits: BigInt(whole + fraction), scale: fraction.length }
}

export function multiplyMoney(quantity: string | number, unitPrice: string | number): string | null {
  const parsedQuantity = parseUnsignedDecimal(quantity)
  const unitMinorUnits = moneyToMinorUnits(unitPrice)
  if (parsedQuantity === null || parsedQuantity.digits <= 0n || unitMinorUnits === null) return null
  const divisor = 10n ** BigInt(parsedQuantity.scale)
  const numerator = parsedQuantity.digits * unitMinorUnits
  const roundedMinorUnits = (numerator + divisor / 2n) / divisor
  return `${roundedMinorUnits / 100n}.${String(roundedMinorUnits % 100n).padStart(2, '0')}`
}

export function sumMoney(values: Array<string | number>): string | null {
  let total = 0n
  for (const value of values) {
    const units = moneyToMinorUnits(value)
    if (units === null) return null
    total += units
  }
  return `${total / 100n}.${String(total % 100n).padStart(2, '0')}`
}

export function subtractMoney(left: string | number, right: string | number): string | null {
  const leftUnits = moneyToMinorUnits(left)
  const rightUnits = moneyToMinorUnits(right)
  if (leftUnits === null || rightUnits === null) return null
  const difference = leftUnits - rightUnits
  const sign = difference < 0n ? '-' : ''
  const absolute = difference < 0n ? -difference : difference
  return `${sign}${absolute / 100n}.${String(absolute % 100n).padStart(2, '0')}`
}

export function formatMoney(value: string | number | undefined, currency = 'USD'): string {
  const units = moneyToMinorUnits(value ?? '0')
  if (units === null) return new Intl.NumberFormat('en-US', { style: 'currency', currency }).format(0)
  const whole = units / 100n
  const fraction = String(units % 100n).padStart(2, '0')
  return new Intl.NumberFormat('en-US', { style: 'currency', currency })
    .formatToParts(whole)
    .map((part) => part.type === 'fraction' ? fraction : part.value)
    .join('')
}
