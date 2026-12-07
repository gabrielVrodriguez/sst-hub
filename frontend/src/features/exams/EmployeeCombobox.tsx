import { useQuery } from '@tanstack/react-query'
import { Check, ChevronsUpDown } from 'lucide-react'
import { useState } from 'react'

import { employeesApi } from '@/api/employees'
import { Button } from '@/components/ui/button'
import { Command, CommandEmpty, CommandGroup, CommandInput, CommandItem, CommandList } from '@/components/ui/command'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { useDebouncedValue } from '@/hooks/use-debounced-value'
import { cn } from '@/lib/utils'

interface EmployeeComboboxProps {
  id: string
  value?: number
  onChange: (employeeId: number | undefined) => void
  placeholder?: string
  invalid?: boolean
  /** Restricts the search to one company (the employee list of a large tenant is long). */
  companyId?: number
  disabled?: boolean
}

/** Employee picker with server-side search by name, CPF or registration number, optionally within one company. */
export function EmployeeCombobox({ id, value, onChange, placeholder = 'Selecione o funcionário', invalid, companyId, disabled }: EmployeeComboboxProps) {
  const [open, setOpen] = useState(false)
  const [term, setTerm] = useState('')
  const debouncedTerm = useDebouncedValue(term)

  const options = useQuery({
    queryKey: ['employees', 'options', companyId, debouncedTerm],
    queryFn: ({ signal }) => employeesApi.search({ companyId, q: debouncedTerm, size: 20 }, signal),
    enabled: open,
  })
  const selected = useQuery({
    queryKey: ['employee', value],
    queryFn: ({ signal }) => employeesApi.get(value as number, signal),
    enabled: value !== undefined,
  })

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button id={id} type="button" variant="outline" role="combobox" aria-expanded={open} aria-invalid={invalid} disabled={disabled}
          className="h-9 w-full justify-between bg-transparent font-normal hover:bg-accent/50 dark:bg-input/30 dark:hover:bg-input/50">
          <span className={cn('truncate', !selected.data && 'text-muted-foreground')}>
            {selected.data ? (companyId ? selected.data.fullName : `${selected.data.fullName} · ${selected.data.companyLegalName}`) : placeholder}
          </span>
          <ChevronsUpDown aria-hidden="true" className="opacity-50" />
        </Button>
      </PopoverTrigger>
      <PopoverContent className="w-(--radix-popover-trigger-width) min-w-64 p-0" align="start">
        <Command shouldFilter={false}>
          <CommandInput placeholder="Buscar por nome, CPF ou matrícula" value={term} onValueChange={setTerm} />
          <CommandList>
            <CommandEmpty>{options.isPending ? 'Carregando…' : 'Nenhum funcionário encontrado.'}</CommandEmpty>
            <CommandGroup>
              {options.data?.items.map((employee) => (
                <CommandItem key={employee.id} value={String(employee.id)} onSelect={() => { onChange(employee.id); setOpen(false) }}>
                  <Check aria-hidden="true" className={cn(value === employee.id ? 'opacity-100' : 'opacity-0')} />
                  <span className="flex flex-col">
                    <span>{employee.fullName}</span>
                    <span className="text-xs text-muted-foreground">
                      {companyId ? `${employee.jobTitle} · ${employee.maskedCpf}` : `${employee.companyLegalName} · ${employee.maskedCpf}`}
                    </span>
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
