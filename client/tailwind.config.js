/** Configuration Tailwind de la page d'accueil (index.html).
 *  Générer le CSS : npm run build:css
 */
module.exports = {
  content: ["./index.html"],
  theme: {
    extend: {
      colors: {
        background: "#f6f6f7",
        surface: "#f6f6f7",
        "surface-container": "#e7e9ec",
        "surface-container-low": "#eeeff1",
        "surface-container-lowest": "#ffffff",
        "surface-container-high": "#e2e4e8",
        "surface-container-highest": "#d4d7dc",
        "primary-container": "#dc2626",
        "on-primary-container": "#ffffff",
        "on-background": "#1f2329",
        "on-surface": "#1f2329",
        tertiary: "#5b6470",
        secondary: "#1d7f56",
        "secondary-container": "#2fb37a",
        "on-secondary-container": "#1f2329"
      },
      spacing: {
        xs: "4px",
        sm: "12px",
        md: "24px",
        lg: "48px",
        xl: "80px",
        gutter: "24px"
      },
      fontFamily: {
        sans: ["Atkinson Hyperlegible", "system-ui", "sans-serif"],
        display: ["Lexend", "system-ui", "sans-serif"]
      }
    }
  }
};
