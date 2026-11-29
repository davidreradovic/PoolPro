import { useContext } from "react";
import { LanguageContext } from "./language-context";

// Vraća { lang, setLang, t }. t("kljuc", { param: vrijednost }) vraća prevedeni tekst.
export const useLanguage = () => useContext(LanguageContext);
