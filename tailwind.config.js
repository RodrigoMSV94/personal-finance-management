/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ["./src/main/resources/templates/**/*.html"],
  theme: {
    extend: {
      colors: {
        primary: "#FFB690",
        "on-primary": "#552100",
        "primary-container": "#F97316",
        "on-primary-container": "#1F0A00",
        secondary: "#45DFA4",
        "on-secondary": "#003825",
        "secondary-container": "#00BD85",
        "on-secondary-container": "#002114",
        tertiary: "#93CCFF",
        "on-tertiary": "#003351",
        "tertiary-container": "#00A2F4",
        "on-tertiary-container": "#001D32",
        error: "#FFB4AB",
        "on-error": "#690005",
        "error-container": "#93000A",
        "on-error-container": "#FFDAD6",
        background: "#141317",
        "on-background": "#E6E1E7",
        surface: "#141317",
        "surface-dim": "#0F0E12",
        "surface-bright": "#3A383D",
        "surface-container-lowest": "#0F0E12",
        "surface-container-low": "#1C1B1F",
        "surface-container": "#201F23",
        "surface-container-high": "#2B292E",
        "surface-container-highest": "#363439",
        "on-surface": "#E6E1E7",
        "surface-variant": "#363439",
        "on-surface-variant": "#C9C5CB",
        outline: "#8C8891",
        "outline-variant": "#3A383D",
        "inverse-surface": "#E6E1E7",
        "inverse-on-surface": "#1C1B1F",
        "inverse-primary": "#9D4300",
        shadow: "#000000",
        scrim: "#000000"
      },
      borderRadius: {
        sm: "2px",
        DEFAULT: "4px",
        md: "6px",
        lg: "8px",
        xl: "12px",
        full: "9999px"
      },
      spacing: {
        xs: "4px",
        sm: "8px",
        md: "16px",
        lg: "24px",
        xl: "32px",
        "2xl": "48px",
        section: "40px",
        "page-margin": "24px"
      },
      fontFamily: {
        display: ["Sora", "sans-serif"],
        headline: ["Sora", "sans-serif"],
        title: ["Sora", "sans-serif"],
        body: ["Manrope", "sans-serif"],
        label: ["Manrope", "sans-serif"],
        mono: ["Space Mono", "monospace"]
      },
      fontSize: {
        "display-lg": ["40px", { lineHeight: "48px", letterSpacing: "-0.75px", fontWeight: "700" }],
        "display-lg-mobile": ["28px", { lineHeight: "34px", letterSpacing: "-0.5px", fontWeight: "700" }],
        "headline-lg": ["28px", { lineHeight: "36px", letterSpacing: "-0.3px", fontWeight: "600" }],
        "headline-md": ["20px", { lineHeight: "28px", letterSpacing: "-0.2px", fontWeight: "600" }],
        "title-md": ["16px", { lineHeight: "24px", fontWeight: "600" }],
        "body-lg": ["16px", { lineHeight: "24px", fontWeight: "500" }],
        "body-md": ["14px", { lineHeight: "20px" }],
        "label-lg": ["14px", { lineHeight: "20px", letterSpacing: "0.2px", fontWeight: "600" }],
        "label-sm": ["12px", { lineHeight: "16px", letterSpacing: "0.4px", fontWeight: "600" }],
        "mono-lg": ["24px", { lineHeight: "32px", letterSpacing: "-0.5px", fontWeight: "700" }],
        "mono-md": ["14px", { lineHeight: "20px" }],
        "mono-sm": ["12px", { lineHeight: "16px", letterSpacing: "0.2px" }]
      },
      transitionDuration: {
        "state-change": "120ms",
        "surface-enter": "220ms",
        "surface-exit": "150ms"
      },
      transitionDelay: {
        "state-change": "0ms",
        "surface-enter": "0ms",
        "surface-exit": "0ms"
      },
      transitionTimingFunction: {
        "state-change": "ease-out",
        "surface-enter": "cubic-bezier(0.2, 0, 0, 1)",
        "surface-exit": "cubic-bezier(0.3, 0, 1, 1)"
      }
    }
  },
  plugins: []
};
