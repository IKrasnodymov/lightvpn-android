package config

import (
	"github.com/metacubex/mihomo/config"
	_ "github.com/metacubex/mihomo/hub/executor"
	"reflect"
	"testing"
)

func TestRussianRouting(t *testing.T) {
	original := []string{"DOMAIN-SUFFIX,example.ru,VPN", "DOMAIN,example.org,DIRECT", "MATCH,VPN"}
	c := &config.RawConfig{Rule: append([]string{}, original...)}
	applyRussianRouting(c, "/tmp/profile", 1)
	if !reflect.DeepEqual(c.Rule, original) {
		t.Fatal("unrelated profile changed")
	}
	c.ProxyGroup = []map[string]any{{"name": "VPN"}, {"name": "Auto"}}
	applyRussianRouting(c, "/tmp/profile", 0)
	if !reflect.DeepEqual(c.Rule, original) {
		t.Fatal("profile rules changed")
	}
	applyRussianRouting(c, "/tmp/profile", 1)
	applyRussianRouting(c, "/tmp/profile", 1)
	if len(c.RuleProvider) != 2 || len(c.Rule) != 8 || c.Rule[0] != original[0] || c.Rule[2] != "DOMAIN-SUFFIX,ru,DIRECT" || c.Rule[6] != "RULE-SET,home-ips,DIRECT,no-resolve" || c.Rule[7] != "MATCH,VPN" {
		t.Fatal(c.Rule, c.RuleProvider)
	}
	applyRussianRouting(c, "/tmp/profile", 2)
	if !reflect.DeepEqual(c.Rule, original) || len(c.RuleProvider) != 0 {
		t.Fatal(c.Rule)
	}
}

func TestRussianRoutingParses(t *testing.T) {
	for _, mode := range []int{0, 1, 2} {
		c, err := config.UnmarshalRawConfig([]byte(`
mode: rule
proxy-groups:
  - {name: VPN, type: select, proxies: [Auto]}
  - {name: Auto, type: select, proxies: [DIRECT]}
rules:
  - MATCH,VPN
`))
		if err != nil {
			t.Fatal(err)
		}
		applyRussianRouting(c, ".", mode)
		parsed, err := config.ParseRawConfig(c)
		if err != nil {
			t.Fatal(err)
		}
		if mode == 1 && (len(parsed.RuleProviders) != 2 || len(parsed.Rules) != 6) {
			t.Fatal("missing rules")
		}
	}
}

func TestSiteRulePriority(t *testing.T) {
	c := &config.RawConfig{Rule: []string{"DOMAIN-SUFFIX,ru,DIRECT", "MATCH,VPN"}}
	applySiteRules(c, "example.org\n*.example.ru\nvpn:secure.example.ru\nbad.site,REJECT")
	want := []string{"DOMAIN-SUFFIX,secure.example.ru,VPN", "DOMAIN,example.org,DIRECT", "DOMAIN-SUFFIX,example.ru,DIRECT", "DOMAIN-SUFFIX,ru,DIRECT", "MATCH,VPN"}
	if !reflect.DeepEqual(c.Rule, want) {
		t.Fatal(c.Rule)
	}
	c.Rule = []string{"MATCH,Other"}
	applySiteRules(c, "example.org")
	if !reflect.DeepEqual(c.Rule, []string{"MATCH,Other"}) {
		t.Fatal(c.Rule)
	}
}
