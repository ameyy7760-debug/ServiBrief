import { expect, test } from '@playwright/test'
import { apiJson, register, unique } from './runtime-helpers'

test('quotation dates, conversion, invoice Other customer, payments and overpayment rules', async ({ request }) => {
  await register(request, 'documents')
  const customerName = unique('Quote customer')
  const customer = await apiJson(request, '/customers', 'POST', {
    name: customerName, email: `${unique('quote')}@example.com`, mobile: '+919900003333', reServiceDate: '2027-09-10',
  })
  expect(customer.response.status()).toBe(201)

  const quote = await apiJson(request, '/quotations', 'POST', {
    customerId: customer.json.id, title: unique('Quotation'), date: '2026-11-29',
    status: 'Approved', subtotal: '240.00', tax: '0.00', total: '240.00',
    lineItems: [{ name: 'Runtime service', quantity: '2', unitPrice: '120.00' }],
  })
  expect(quote.response.status()).toBe(201)
  expect(String(quote.json.issueDate || quote.json.date)).toContain('2026-11-29')
  const convert = await apiJson(request, `/quotations/${quote.json.id}/convert`, 'POST')
  expect(convert.response.status()).toBe(200)
  expect(convert.json.quotationId).toBe(quote.json.id)
  const convertedAgain = await apiJson(request, `/quotations/${quote.json.id}/convert`, 'POST')
  expect(convertedAgain.response.status()).toBe(422)
  const updateInvoiceDate = await apiJson(request, `/invoices/${convert.json.id}`, 'PUT', {
    date: '2026-11-28', reServiceDate: '2027-09-12',
  })
  expect(updateInvoiceDate.response.status()).toBe(200)
  expect(String(updateInvoiceDate.json.issueDate)).toContain('2026-11-28')
  expect(String(updateInvoiceDate.json.reServiceDate)).toContain('2027-09-12')

  const partial = await apiJson(request, '/payments', 'POST', {
    invoiceId: convert.json.id, amount: '100.00', method: 'CASH', reference: unique('pay'), paidOn: '2026-11-29',
  })
  expect(partial.response.status()).toBe(201)
  const overpay = await apiJson(request, '/payments', 'POST', {
    invoiceId: convert.json.id, amount: '141.00', method: 'BANK_TRANSFER', paidOn: '2026-11-29',
  })
  expect(overpay.response.status()).toBe(422)
  const remaining = await apiJson(request, '/payments', 'POST', {
    invoiceId: convert.json.id, amount: '140.00', method: 'UPI', paidOn: '2026-11-29',
  })
  expect(remaining.response.status()).toBe(201)
  const paid = await apiJson(request, `/invoices/${convert.json.id}`)
  expect(Number(paid.json.balance)).toBe(0)
  expect(String(paid.json.status).toLowerCase()).toBe('paid')

  const invoiceOther = await apiJson(request, '/invoices', 'POST', {
    customerId: 'other', customerDetails: {
      customerName: unique('Other customer'), email: `${unique('other')}@example.com`, mobile: '+919900004444',
    }, date: '2026-11-27', reServiceDate: '2027-10-01', total: '50.00',
    subtotal: '50.00', tax: '0.00', lineItems: [{ name: 'Other work', quantity: '1', unitPrice: '50.00' }],
  })
  expect(invoiceOther.response.status()).toBe(201)
  expect(invoiceOther.json.customerId).toBeTruthy()
  expect(String(invoiceOther.json.issueDate)).toContain('2026-11-27')
  expect(String(invoiceOther.json.reServiceDate)).toContain('2027-10-01')

  await request.delete(`http://localhost:8081/api/v1/payments/${partial.json.id}`)
  await request.delete(`http://localhost:8081/api/v1/payments/${remaining.json.id}`)
  await request.delete(`http://localhost:8081/api/v1/invoices/${invoiceOther.json.id}`)
  await request.delete(`http://localhost:8081/api/v1/invoices/${convert.json.id}`)
  await request.delete(`http://localhost:8081/api/v1/quotations/${quote.json.id}`)
  await request.delete(`http://localhost:8081/api/v1/customers/${customer.json.id}`)
  await request.delete(`http://localhost:8081/api/v1/customers/${invoiceOther.json.customerId}`)
})
