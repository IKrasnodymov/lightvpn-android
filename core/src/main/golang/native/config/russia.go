package config

import (
	"github.com/metacubex/mihomo/config"
	"path"
	"strings"
)

// Only modify the running LightVPN profile. Leave imports and explicit exceptions intact.
func applyRussianRouting(c *config.RawConfig, dir string, mode int) {
	if mode != 1 && mode != 2 || len(c.Rule) == 0 || c.Rule[len(c.Rule)-1] != "MATCH,VPN" {
		return
	}
	vpn, auto := false, false
	for _, g := range c.ProxyGroup {
		vpn = vpn || g["name"] == "VPN"
		auto = auto || g["name"] == "Auto"
	}
	if !vpn || !auto {
		return
	}
	const base = "https://github.com/MetaCubeX/meta-rules-dat/raw/meta/geo/"
	lists := map[string]string{"home-sites": "geosite/category-ru.mrs", "home-ips": "geoip/ru.mrs"}
	for name, file := range lists {
		if existing, ok := c.RuleProvider[name]; ok && existing["url"] != base+file {
			return
		}
	}
	rules := c.Rule[:0]
	for _, r := range c.Rule {
		switch strings.ToLower(r) {
		case "domain-suffix,ru,direct", "domain-suffix,su,direct", "domain-suffix,xn--p1ai,direct", "rule-set,home-sites,direct", "rule-set,home-ips,direct,no-resolve", "match,vpn":
		default:
			rules = append(rules, r)
		}
	}
	if mode == 1 {
		if c.RuleProvider == nil {
			c.RuleProvider = make(map[string]map[string]any)
		}
		for name, file := range lists {
			behavior := "domain"
			if name == "home-ips" {
				behavior = "ipcidr"
			}
			c.RuleProvider[name] = map[string]any{"type": "http", "behavior": behavior, "format": "mrs", "interval": 21600, "url": base + file, "path": path.Join(dir, "providers", "rules", name+".mrs"), "proxy": "DIRECT"}
		}
		c.DNS.DirectNameServer = []string{"https://77.88.8.8/dns-query", "77.88.8.8"}
		rules = append(rules, "DOMAIN-SUFFIX,ru,DIRECT", "DOMAIN-SUFFIX,su,DIRECT", "DOMAIN-SUFFIX,xn--p1ai,DIRECT", "RULE-SET,home-sites,DIRECT", "RULE-SET,home-ips,DIRECT,no-resolve")
	} else {
		for name := range lists {
			delete(c.RuleProvider, name)
		}
	}
	c.Rule = append(rules, "MATCH,VPN")
}

// User rules have priority over geographic lists. Ignore other profile formats.
func applySiteRules(c *config.RawConfig, sites string) {
	if len(c.Rule) == 0 || c.Rule[len(c.Rule)-1] != "MATCH,VPN" {
		return
	}
	var forced, direct []string
	for _, raw := range strings.Fields(sites) {
		name := strings.TrimPrefix(strings.TrimPrefix(raw, "vpn:"), "*.")
		if !strings.Contains(name, ".") || strings.ContainsAny(name, ",:/\\*") || strings.HasPrefix(name, ".") {
			continue
		}
		if strings.HasPrefix(raw, "vpn:") {
			forced = append(forced, "DOMAIN-SUFFIX,"+name+",VPN")
		} else if strings.HasPrefix(raw, "*.") {
			direct = append(direct, "DOMAIN-SUFFIX,"+name+",DIRECT")
		} else {
			direct = append(direct, "DOMAIN,"+name+",DIRECT")
		}
	}
	c.Rule = append(append(forced, direct...), c.Rule...)
}
