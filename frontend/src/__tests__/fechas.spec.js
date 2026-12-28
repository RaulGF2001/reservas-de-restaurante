import { describe, expect, it } from 'vitest'
import { aInstante, fechaDe, horaDe, sumarDias } from '@/fechas'

describe('fechas en la hora del restaurante', () => {
  it.each([
    ['2027-01-10', '21:00', '2027-01-10T20:00:00.000Z'], // invierno, UTC+1
    ['2027-07-10', '21:00', '2027-07-10T19:00:00.000Z'], // verano, UTC+2
    ['2027-03-28', '01:30', '2027-03-28T00:30:00.000Z'], // justo antes del cambio de marzo
    ['2027-03-28', '03:30', '2027-03-28T01:30:00.000Z'], // justo después
    ['2027-10-31', '01:30', '2027-10-30T23:30:00.000Z'], // justo antes del cambio de octubre
    ['2027-10-31', '03:30', '2027-10-31T02:30:00.000Z'], // justo después
  ])('%s %s es %s, y al revés', (fecha, hora, instante) => {
    expect(aInstante(fecha, hora)).toBe(instante)
    expect(fechaDe(instante)).toBe(fecha)
    expect(horaDe(instante)).toBe(hora)
  })

  it('suma días aunque cambie el mes, el año o la hora', () => {
    expect(sumarDias('2026-12-31', 1)).toBe('2027-01-01')
    expect(sumarDias('2027-03-28', 1)).toBe('2027-03-29')
    expect(sumarDias('2027-03-01', -1)).toBe('2027-02-28')
  })
})
