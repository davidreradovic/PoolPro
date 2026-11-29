import { useEffect, useState } from "react";
import { useAuth } from "../context/useAuth";
import { useLanguage } from "../context/useLanguage";
import { apiFetch } from "../utils/api";

const ITEMS_PER_PAGE = 8;
const SEARCH_DEBOUNCE_MS = 350;

// vrijednost u <select> -> sort parametar koji backend razumije (polje,smjer)
const SORT_PARAMS = {
  name: "title,asc",
  price_asc: "unitPrice,asc",
  price_desc: "unitPrice,desc",
};

export function ShopPage({ setPage, setSelectedProduct }) {
  const { user } = useAuth();
  const { t } = useLanguage();
  const isSupervisor = user?.role === "SUPERVISOR";

  const [categories, setCategories] = useState([]);
  const [category, setCategory] = useState(""); // prazno = sve kategorije
  const [searchInput, setSearchInput] = useState("");
  const [search, setSearch] = useState("");
  const [sort, setSort] = useState("name");
  const [currentPage, setCurrentPage] = useState(1);

  const [items, setItems] = useState([]);
  const [totalItems, setTotalItems] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);

  // kategorije za bočni meni dolaze iz baze, pa novi artikal sa novom kategorijom odmah dobije svoju stavku
  useEffect(() => {
    let ignore = false;
    apiFetch("/items/categories")
      .then((res) => {
        if (!ignore && Array.isArray(res)) setCategories(res);
      })
      .catch((e) => console.error("Failed to fetch categories", e));
    return () => {
      ignore = true;
    };
  }, []);

  // pretraga se šalje tek kad korisnik pauzira s kucanjem, da se ne šalje zahtjev na svako slovo
  useEffect(() => {
    const timer = setTimeout(() => {
      const next = searchInput.trim();
      setSearch((prev) => {
        if (prev !== next) setCurrentPage(1);
        return next;
      });
    }, SEARCH_DEBOUNCE_MS);
    return () => clearTimeout(timer);
  }, [searchInput]);

  // pretraga, filter, sortiranje i paginacija rade na serveru
  useEffect(() => {
    let ignore = false;

    const params = new URLSearchParams({
      page: String(currentPage - 1),
      size: String(ITEMS_PER_PAGE),
      sort: SORT_PARAMS[sort],
    });
    if (search) params.set("q", search);
    if (category) params.set("category", category);
    if (!isSupervisor) params.set("inStock", "true");

    const fetchItems = async () => {
      setLoading(true);
      setError(false);
      try {
        const res = await apiFetch(`/items?${params.toString()}`);
        if (ignore) return;
        setItems(Array.isArray(res?.content) ? res.content : []);
        setTotalItems(res?.totalElements ?? 0);
        setTotalPages(Math.max(1, res?.totalPages ?? 1));
      } catch (e) {
        if (ignore) return;
        console.error("Failed to fetch items", e);
        setError(true);
      }
      if (!ignore) setLoading(false);
    };

    fetchItems();
    // ako stigne stariji odgovor nakon novijeg zahtjeva, odbacuje se
    return () => {
      ignore = true;
    };
  }, [currentPage, search, category, sort, isSupervisor, reloadKey]);

  const changeCategory = (next) => {
    setCategory(next);
    setCurrentPage(1);
  };

  const changeSort = (next) => {
    setSort(next);
    setCurrentPage(1);
  };

  const clearFilters = () => {
    setSearchInput("");
    setSearch("");
    setCategory("");
    setCurrentPage(1);
  };

  const hasFilters = Boolean(search) || category !== "";
  const categoryLabel = category || t("shop.allProducts");

  return (
    <div className="shop-layout">
      <div className="shop-sidebar">
        <h4>{t("shop.browseBy")}</h4>
        {["", ...categories].map((c) => (
          <button
            key={c || "all"}
            className={`sidebar-link ${category === c ? "active" : ""}`}
            onClick={() => changeCategory(c)}
          >
            {c || t("shop.allProducts")}
          </button>
        ))}
      </div>
      <div className="shop-main">
        <div
          style={{
            width: "100%",
            height: 200,
            background: "linear-gradient(135deg,#0093B2,#006a85)",
            borderRadius: 10,
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            marginBottom: 24,
            color: "#fff",
          }}
        >
          <div style={{ textAlign: "center" }}>
            <h2 style={{ fontFamily: "'Playfair Display',serif", fontSize: "1.8rem" }}>{t("shop.heroTitle")}</h2>
            <p style={{ opacity: 0.8, fontSize: "0.9rem" }}>{t("shop.heroSubtitle")}</p>
          </div>
        </div>
        <div className="shop-toolbar">
          <div>
            <div className="breadcrumb">
              {t("shop.breadcrumbHome")} &gt; <span onClick={() => changeCategory("")}>{t("shop.allProducts")}</span>
              {category !== "" && ` > ${category}`}
            </div>
            <div style={{ fontWeight: 700, fontSize: "1.1rem" }}>{categoryLabel}</div>
            <div className="shop-count" aria-live="polite">
              {!loading && !error && t("shop.count", { count: totalItems })}
              {!loading && !error && totalItems > 0 && ` - ${t("shop.pageOf", { page: currentPage, total: totalPages })}`}
            </div>
            <label className="shop-mobile-filter">
              <span>{t("shop.filterByType")}</span>
              <select className="form-select" value={category} onChange={(e) => changeCategory(e.target.value)}>
                <option value="">{t("shop.allProducts")}</option>
                {categories.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
            </label>
          </div>
          <div className="shop-actions">
            <input
              className="form-input shop-search"
              type="search"
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
              placeholder={t("shop.searchPlaceholder")}
              aria-label={t("shop.searchPlaceholder")}
              maxLength={100}
            />
            <select
              className="form-select"
              style={{ width: "auto" }}
              value={sort}
              onChange={(e) => changeSort(e.target.value)}
              aria-label={t("shop.sortName")}
            >
              <option value="name">{t("shop.sortName")}</option>
              <option value="price_asc">{t("shop.sortPriceAsc")}</option>
              <option value="price_desc">{t("shop.sortPriceDesc")}</option>
            </select>
          </div>
        </div>
        <div className="products-grid">
          {loading ? (
            <p style={{ gridColumn: "1/-1", textAlign: "center", padding: 40, color: "var(--mid)" }}>
              {t("shop.loading")}
            </p>
          ) : error ? (
            <p style={{ gridColumn: "1/-1", textAlign: "center", padding: 40, color: "var(--mid)" }}>
              {t("shop.loadError")}
              <button
                className="btn-secondary"
                style={{ display: "block", margin: "16px auto 0" }}
                onClick={() => setReloadKey((k) => k + 1)}
              >
                {t("shop.retry")}
              </button>
            </p>
          ) : items.length === 0 ? (
            <p style={{ gridColumn: "1/-1", textAlign: "center", padding: 40, color: "var(--mid)" }}>
              {search ? t("shop.noResultsFor", { query: search }) : t("shop.noResults")}
              {hasFilters && (
                <button className="btn-secondary" style={{ display: "block", margin: "16px auto 0" }} onClick={clearFilters}>
                  {t("shop.clearFilters")}
                </button>
              )}
            </p>
          ) : (
            items.map((item) => (
              <div
                key={item.idItem}
                className="product-card"
                onClick={() => {
                  setSelectedProduct(item);
                  setPage("product");
                }}
              >
                {item.imgUrl ? (
                  <img className="product-card-img" src={item.imgUrl} alt={item.title} style={{ objectFit: "cover" }} />
                ) : (
                  <div
                    className="product-card-img"
                    style={{ background: "#f0f0f0", display: "flex", alignItems: "center", justifyContent: "center", fontSize: "2rem" }}
                  >
                    📦
                  </div>
                )}
                <div className="product-card-body">
                  <div className="product-card-name">{item.title}</div>
                  <div style={{ fontSize: "0.8rem", color: "var(--mid)", marginBottom: 8 }}>{item.category}</div>
                  <div style={{ fontSize: "0.8rem", color: "var(--mid)", marginBottom: 8 }}>
                    {t("shop.stock", { qty: item.quantity })}
                  </div>
                  <div className="product-card-price">{Number(item.unitPrice).toFixed(2)} KM</div>
                </div>
              </div>
            ))
          )}
        </div>
        {!loading && !error && totalPages > 1 && (
          <div className="shop-pagination" aria-label={t("shop.pagination")}>
            <button
              className="pagination-btn"
              type="button"
              disabled={currentPage === 1}
              onClick={() => setCurrentPage((page) => Math.max(1, page - 1))}
            >
              {t("common.previous")}
            </button>
            {Array.from({ length: totalPages }, (_, index) => index + 1).map((page) => (
              <button
                key={page}
                className={`pagination-btn ${currentPage === page ? "active" : ""}`}
                type="button"
                aria-current={currentPage === page ? "page" : undefined}
                onClick={() => setCurrentPage(page)}
              >
                {page}
              </button>
            ))}
            <button
              className="pagination-btn"
              type="button"
              disabled={currentPage === totalPages}
              onClick={() => setCurrentPage((page) => Math.min(totalPages, page + 1))}
            >
              {t("common.next")}
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
