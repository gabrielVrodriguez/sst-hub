import { useQuery } from '@tanstack/react-query'
import { Check, ChevronsUpDown } from 'lucide-react'
import { useState } from 'react'

import { companiesApi } from '@/api/companies'
import { Button } from '@/components/ui/button'
import { Command, CommandEmpty, CommandGroup, CommandInput, CommandItem, CommandList } from '@/components/ui/command'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { useDebouncedValue } from '@/hooks/use-debounced-value'
import { cn } from '@/lib/utils'

interface CompanyComboboxProps {
  id: string
  value?: number
  onChange: (companyId: number | undefined) => void
  placeholder?: string
  disabled?: boolean
  invalid?: boolean
}

/** Company picker with server-side search, so it scales beyond a handful of companies. */
export function CompanyCombobox({ id, value, onChange, placeholder = 'Selecione a empresa', disabled, invalid }: CompanyComboboxProps) {
  const [open, setOpen] = useState(false)
  const [term, setTerm] = useState('')
  const debouncedTerm = useDebouncedValue(term)

  const options = useQuery({
    queryKey: ['companies', 'options', debouncedTerm],
    queryFn: ({ signal }) => companiesApi.search({ q: debouncedTerm, size: 20 }, signal),
    enabled: open,
  })
  // The selected company may not be in the current options (e.g. preselected from the URL).
  const selected = useQuery({
    queryKey: ['company', value],
    queryFn: ({ signal }) => companiesApi.get(value as number, signal),
    enabled: value !== undefined,
  })

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button
          id={id}
          type="button"
          variant="outline"
          role="combobox"
          aria-expanded={open}
          aria-invalid={invalid}
          disabled={disabled}
          className="h-9 w-full justify-between bg-transparent font-normal hover:bg-accent/50 dark:bg-input/30 dark:hover:bg-input/50"
        >
          <span className={cn('truncate', !selected.data && 'text-muted-foreground')}>
            {selected.data?.legalName ?? placeholder}
          </span>
          <ChevronsUpDown aria-hidden="true" className="opacity-50" />
        </Button>
      </PopoverTrigger>
      <PopoverContent className="w-(--radix-popover-trigger-width) min-w-64 p-0" align="start">
        <Command shouldFilter={false}>
          <CommandInput placeholder="Buscar por nome ou CNPJ" value={term} onValueChange={setTerm} />
          <CommandList>
            <CommandEmpty>{options.isPending ? 'Carregando…' : 'Nenhuma empresa encontrada.'}</CommandEmpty>
            <CommandGroup>
              {options.data?.items.map((company) => (
                <CommandItem
                  key={company.id}
                  value={String(company.id)}
                  onSelect={() => {
                    onChange(company.id)
                    setOpen(false)
                  }}
                >
                  <Check aria-hidden="true" className={cn(value === company.id ? 'opacity-100' : 'opacity-0')} />
                  <span className="flex flex-col">
                    <span>{company.legalName}</span>
                    <span className="font-mono text-xs text-muted-foreground">{company.cnpj}</span>
                  </span>
                </CommandItem>
              ))}
            </CommandGroup>
          </CommandList>
        </Command>
      </PopoverContent>
    </Popover>
  )
}
