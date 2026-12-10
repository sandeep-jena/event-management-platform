import { useState } from 'react'

export default function PhoneInput({ value, onValueChange, required, ...props }) {
  const [previewValue, setPreviewValue] = useState('')
  const current = value ?? previewValue
  return <input {...props} type="tel" inputMode="numeric" maxLength={10} pattern="[0-9]{10}"
    required={required} value={current} title="Phone number must contain exactly 10 digits."
    onInvalid={e => e.target.setCustomValidity('Phone number must contain exactly 10 digits.')}
    onChange={e => {
      e.target.setCustomValidity('')
      const digits = e.target.value.replace(/[^0-9]/g, '').slice(0, 10)
      setPreviewValue(digits)
      onValueChange?.(digits)
    }} />
}
