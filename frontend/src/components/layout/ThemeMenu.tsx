import { Monitor, Moon, Sun } from 'lucide-react'

import { THEME_LABELS, type ThemePreference } from '@/components/theme/theme'
import { useTheme } from '@/components/theme/useTheme'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuLabel,
  DropdownMenuRadioGroup,
  DropdownMenuRadioItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { SidebarMenuButton } from '@/components/ui/sidebar'

const ICONS: Record<ThemePreference, typeof Sun> = { system: Monitor, light: Sun, dark: Moon }
const OPTIONS: ThemePreference[] = ['system', 'light', 'dark']

/** Light, dark or follow the operating system, from the sidebar footer. */
export function ThemeMenu() {
  const { preference, setPreference } = useTheme()
  const Icon = ICONS[preference]

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <SidebarMenuButton tooltip={`Tema: ${THEME_LABELS[preference]}`} aria-label={`Tema: ${THEME_LABELS[preference]}`}>
          <Icon aria-hidden="true" />
          <span>Tema: {THEME_LABELS[preference]}</span>
        </SidebarMenuButton>
      </DropdownMenuTrigger>
      <DropdownMenuContent side="top" align="start" className="min-w-48">
        <DropdownMenuLabel>Aparência</DropdownMenuLabel>
        <DropdownMenuRadioGroup value={preference} onValueChange={(value) => setPreference(value as ThemePreference)}>
          {OPTIONS.map((option) => {
            const OptionIcon = ICONS[option]
            return (
              <DropdownMenuRadioItem key={option} value={option}>
                <OptionIcon aria-hidden="true" />
                {THEME_LABELS[option]}
              </DropdownMenuRadioItem>
            )
          })}
        </DropdownMenuRadioGroup>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
