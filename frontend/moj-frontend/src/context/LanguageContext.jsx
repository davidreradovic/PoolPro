import { useCallback, useEffect, useMemo, useState } from "react";
import { DEFAULT_LANGUAGE, SUPPORTED_LANGUAGES, translations } from "../i18n/translations";
import { LanguageContext } from "./language-context";

const STORAGE_KEY = "poolpro_lang";

const readStoredLanguage = () => {
  try {
    const stored = localStorage.getItem(STORAGE_KEY);
    return SUPPORTED_LANGUAGES.includes(stored) ? stored : DEFAULT_LANGUAGE;
  } catch {
    return DEFAULT_LANGUAGE;
  }
};

export function LanguageProvider({ children }) {
  const [lang, setLangState] = useState(readStoredLanguage);

  const setLang = useCallback((next) => {
    if (!SUPPORTED_LANGUAGES.includes(next)) return;
    setLangState(next);
    try {
      localStorage.setItem(STORAGE_KEY, next);
    } catch {
      // localStorage može biti nedostupan (privatni mod); jezik ostaje samo za ovu sesiju
    }
  }, []);

  // <html lang="..."> pomaže čitačima ekrana i provjeri pravopisa u pregledniku
  useEffect(() => {
    document.documentElement.lang = lang;
  }, [lang]);

  const value = useMemo(() => {
    const t = (key, params = {}) => {
      // ako ključ fali u izabranom jeziku, pada na engleski, a zatim na sam ključ (lakše uočiti propust)
      const template = translations[lang]?.[key] ?? translations.en[key] ?? key;
      return template.replace(/\{(\w+)\}/g, (_, name) => (params[name] !== undefined ? params[name] : `{${name}}`));
    };
    return { lang, setLang, t };
  }, [lang, setLang]);

  return <LanguageContext.Provider value={value}>{children}</LanguageContext.Provider>;
}
