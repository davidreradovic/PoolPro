import { useEffect, useState } from "react";
import { apiFetch, setSessionActive } from "../utils/api";
import { AuthContext } from "./auth-context";

const STORAGE_KEY = "poolpro_user";

// U localStorage ide samo profil; tokena nema nigdje u JavaScriptu
const toProfile = (u) => ({
    id: u.id || u.idUser,
    idUser: u.idUser ?? u.id,
    username: u.username,
    firstName: u.firstName,
    lastName: u.lastName,
    email: u.email,
    role: u.role,
});

const readStoredProfile = () => {
    try {
        const raw = JSON.parse(localStorage.getItem(STORAGE_KEY));
        return raw ? toProfile(raw) : null;
    } catch {
        return null;
    }
};

export function AuthProvider({ children }) {
    const [user, setUser] = useState(null);
    const [previewRole, setPreviewRoleState] = useState(null);
    // dok se sesija provjerava kod servera, ne prikazujemo aplikaciju
    const [loading, setLoading] = useState(() => readStoredProfile() !== null);

    // api.js javlja kad sesija istekne (osvjezavanje nije uspjelo)
    useEffect(() => {
        const onExpired = () => {
            setUser(null);
            setPreviewRoleState(null);
        };
        window.addEventListener("poolpro:session-expired", onExpired);
        return () => window.removeEventListener("poolpro:session-expired", onExpired);
    }, []);

    // pri ucitavanju stranice pitamo server ko je prijavljen (kolacic se salje sam)
    useEffect(() => {
        const stored = readStoredProfile();
        if (!stored) return undefined;

        // odmah ukloni eventualne stare tokene iz localStorage
        localStorage.setItem(STORAGE_KEY, JSON.stringify(stored));
        setSessionActive(true);

        let cancelled = false;
        apiFetch("/auth/me")
            .then((me) => {
                if (cancelled) return;
                const profile = toProfile(me);
                localStorage.setItem(STORAGE_KEY, JSON.stringify(profile));
                setUser(profile);
            })
            .catch(() => {
                if (cancelled) return;
                setSessionActive(false);
                localStorage.removeItem(STORAGE_KEY);
                setUser(null);
            })
            .finally(() => {
                if (!cancelled) setLoading(false);
            });

        return () => {
            cancelled = true;
        };
    }, []);

    const effectiveUser =
        user && user.role === "SUPERVISOR" && previewRole
            ? { ...user, role: previewRole, actualRole: "SUPERVISOR" }
            : user;

    const login = (u) => {
        const profile = toProfile(u);
        setSessionActive(true);
        setUser(profile);
        setPreviewRoleState(null);
        localStorage.setItem(STORAGE_KEY, JSON.stringify(profile));
    };

    const logout = () => {
        // server ponistava refresh token i brise oba kolacica
        apiFetch("/auth/logout", { method: "POST" }).catch(() => { });
        setSessionActive(false);
        setUser(null);
        setPreviewRoleState(null);
        localStorage.removeItem(STORAGE_KEY);
    };

    const setPreviewRole = (role) => {
        if (user?.role !== "SUPERVISOR") return;
        setPreviewRoleState(role === "SUPERVISOR" ? null : role);
    };

    return (
        <AuthContext.Provider
            value={{
                user: effectiveUser,
                realUser: user,
                actualRole: user?.role || null,
                effectiveRole: effectiveUser?.role || null,
                previewRole,
                setPreviewRole,
                login,
                logout,
            }}
        >
            {loading ? (
                <div className="empty" style={{ marginTop: 60 }}>
                    <p>Loading...</p>
                </div>
            ) : (
                children
            )}
        </AuthContext.Provider>
        
    ); 
}