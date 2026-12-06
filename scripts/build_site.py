#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-2.0-or-later
# Copyright (C) 2026 Abhishek Sengar

import html
import json
import math
import re
import shutil
import subprocess
import tempfile
from datetime import date
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
SITE_SOURCE = REPO_ROOT / "site-src"
PAGES_SOURCE = SITE_SOURCE / "pages"
STATIC_SOURCE = SITE_SOURCE / "static"
MANIFEST_SOURCE = SITE_SOURCE / "pages.json"
LAYOUT_SOURCE = SITE_SOURCE / "layout.html"
FOOTER_SOURCE = SITE_SOURCE / "footer.html"
OUTPUT_DIRECTORY = REPO_ROOT
PAGES_DIRECTORY_NAME = "site"
PAGES_DIRECTORY = OUTPUT_DIRECTORY / PAGES_DIRECTORY_NAME
ROOT_PAGES = {"", "404.html"}
SEARCH_INDEX_PATH = f"{PAGES_DIRECTORY_NAME}/search-index.json"

SITE_URL = "https://FedJVM.github.io"
SITE_NAME = "FedJVM"
SITE_TAGLINE = "Federated systems on the Java Virtual Machine"
REPOSITORY_URL = "https://github.com/FedJVM/FedJVM.github.io"
SOCIAL_IMAGE_PATH = f"{PAGES_DIRECTORY_NAME}/social-card.png"
PREVIEWS_PATH = f"{PAGES_DIRECTORY_NAME}/previews"
PREVIEW_RENDERER = REPO_ROOT / "scripts" / "PreviewImages.java"
PREVIEW_SITE_HOST = "FedJVM.github.io"
KEYSTONE_SOURCE_DIRECTORY_NAME = "keystone"
KEYSTONE_SOURCE = REPO_ROOT / KEYSTONE_SOURCE_DIRECTORY_NAME
CODE_BUNDLE_PATH = f"{PAGES_DIRECTORY_NAME}/keystone/code/keystone-code.json"
CODE_BROWSE_URL = f"{REPOSITORY_URL}/blob/main/{KEYSTONE_SOURCE_DIRECTORY_NAME}/"
SECTION_KICKERS = {
    "home": "Federated systems on the JVM",
    "projects": "FedJVM projects",
    "keystone": "Keystone · FedJVM project",
    "demo": "Keystone · live demo",
    "java": "Java concepts",
    "articles": "Design articles",
    "tutorials": "Keystone tutorial",
    "code": "Keystone · source code",
    "about": "About FedJVM",
}
LOGO_PATH = f"{PAGES_DIRECTORY_NAME}/apple-touch-icon.png"
AUTHOR_NAME = "Abhishek Sengar"
AUTHOR_LINKS = ["https://github.com/monad-one", "https://www.linkedin.com/in/abhishek-sengar"]

SITE_TABS = [
    {"section": "projects", "label": "Projects", "path": "site/projects/", "is_secondary": True},
    {"section": "keystone", "label": "Keystone", "path": "site/keystone/", "covers_sections": {"demo", "code"}},
    {"section": "tutorials", "label": "Tutorial", "path": "site/keystone/tutorials/", "is_secondary": True},
    {"section": "java", "label": "Java", "path": "site/java/", "starts_group": True},
    {"section": "articles", "label": "Articles", "path": "site/articles/"},
    {"section": "about", "label": "About", "path": "site/about/", "is_about": True},
]
LAYOUTS = {"home", "doc", "page", "app", "code"}
DOC_LAYOUT = "doc"
LAYOUTS_WITHOUT_FOOTER = {"code"}
READING_WORDS_PER_MINUTE = 220
DEFAULT_SITEMAP_PRIORITY = "0.7"
DESCRIPTION_LENGTH_RANGE = (70, 175)
MAX_TITLE_LENGTH = 65

LIST_MARKERS = {
    "{{project-cards}}": "render_project_cards",
    "{{article-list}}": "render_article_list",
    "{{tutorial-list}}": "render_tutorial_list",
    "{{java-list}}": "render_java_list",
    "{{latest-reading}}": "render_latest_reading",
    "{{official-resources}}": "render_official_resources",
}

HEADING_PATTERN = re.compile(r'<h2 id="([^"]+)">(.*?)</h2>', re.S)
HEADING_ONE_PATTERN = re.compile(r"<h1[\s>]")
HEADING_ONE_TEXT_PATTERN = re.compile(r"<h1[^>]*>(.*?)</h1>", re.S)
TAG_PATTERN = re.compile(r"<[^>]+>")
WHITESPACE_PATTERN = re.compile(r"\s+")
TABLE_PATTERN = re.compile(r"<table>.*?</table>", re.S)
CODE_BLOCK_PATTERN = re.compile(r"<pre.*?</pre>", re.S)
FAQ_ENTRY_PATTERN = re.compile(r"<details>\s*<summary>(.*?)</summary>\s*<p>(.*?)</p>\s*</details>", re.S)
INTERNAL_LINK_PATTERN = re.compile(r'(?:href|src)="/(?!/)([^"#?]*)')
MODULE_IMPORT_PATTERN = re.compile(r'from "/(?!/)([^"]+)"|import "/(?!/)([^"]+)"')
UNEXPANDED_TOKEN_PATTERN = re.compile(r"\{\{[\w-]+\}\}")
HTML_COMMENT_PATTERN = re.compile(r"<!--")
IMAGE_TAG_PATTERN = re.compile(r"<img\b[^>]*>", re.S)
ATTRIBUTE_PATTERN = re.compile(r'([\w-]+)="([^"]*)"')
FIGURE_PATTERN = re.compile(r'<figure class="figure">\s*(<img\b[^>]*>)\s*(?:<figcaption>(.*?)</figcaption>)?', re.S)


def build_site():
    manifest = json.loads(MANIFEST_SOURCE.read_text())
    site = describe_site(manifest)
    refuse_manifest_problems(site)
    reset_output()
    rendered_pages = {page["path"]: render_page(site, page) for page in site["pages"]}
    refuse_rendered_problems(site, rendered_pages)
    for path, rendered in rendered_pages.items():
        write_page(path, rendered)
    refuse_broken_module_imports()
    write_code_bundle()
    draw_preview_images(site)
    write_search_index(site)
    write_sitemap(site)
    write_robots()
    indexed_count = len([page for page in site["pages"] if is_indexed(page)])
    print(f"built {len(rendered_pages)} pages ({indexed_count} in the sitemap)")
    print(f"index.html, 404.html, sitemap.xml and robots.txt at the root, everything else in {PAGES_DIRECTORY_NAME}/")


def describe_site(manifest):
    pages = manifest["pages"]
    navigation = manifest["navigation"]
    pages_by_path = {page["path"]: page for page in pages}
    dates = source_dates([source_file(page) for page in pages])
    for page in pages:
        page["body"] = (source_file(page)).read_text()
        page["modified"], page["published"] = dates[source_file(page)]
        page["figures"] = figures_in(page["body"])
    return {
        "pages": pages,
        "navigation": navigation,
        "pages_by_path": pages_by_path,
        "doc_pages": [pages_by_path[path] for group in navigation for path, _label in group["items"]],
        "projects": manifest["projects"],
        "resource_groups": manifest["resource_groups"],
        "layout": LAYOUT_SOURCE.read_text(),
        "footer": FOOTER_SOURCE.read_text().rstrip("\n"),
    }


def figures_in(body):
    figures = []
    for image_tag, caption in FIGURE_PATTERN.findall(body):
        attributes = dict(ATTRIBUTE_PATTERN.findall(image_tag))
        figures.append({"src": attributes.get("src", ""), "alt": html.unescape(attributes.get("alt", "")),
                        "caption": plain_text(caption or ""), "width": attributes.get("width"),
                        "height": attributes.get("height")})
    return figures


def page_images(page):
    preview = {"src": f"/{preview_path(page)}", "alt": preview_title(page), "caption": page["description"],
               "width": "1200", "height": "630"}
    return [preview] + [figure for figure in page["figures"] if figure["src"].startswith(f"/{PAGES_DIRECTORY_NAME}/")]


def image_object(image):
    schema = {"@type": "ImageObject", "contentUrl": absolute_url(image["src"].lstrip("/")), "name": image["alt"]}
    if image["caption"]:
        schema["caption"] = image["caption"]
    if image["width"] and image["height"]:
        schema["width"], schema["height"] = int(image["width"]), int(image["height"])
    return schema


def source_file(page):
    return PAGES_SOURCE / f"{page['source']}.html"


def reset_output():
    if PAGES_DIRECTORY.exists():
        shutil.rmtree(PAGES_DIRECTORY)
    shutil.copytree(STATIC_SOURCE, PAGES_DIRECTORY, ignore=shutil.ignore_patterns(".*"))
    (OUTPUT_DIRECTORY / ".nojekyll").write_text("")


def render_page(site, page):
    body = link_figure_images(wrap_tables(expand_list_markers(site, page["body"])))
    is_doc = page["layout"] == DOC_LAYOUT
    headings = HEADING_PATTERN.findall(body)
    section = section_of(site, page)
    replacements = {
        "footer": "" if page["layout"] in LAYOUTS_WITHOUT_FOOTER else site["footer"],
        "title": html.escape(page["title"]),
        "description": html.escape(page["description"]),
        "keywords": html.escape(", ".join(page.get("keywords", []))),
        "author": AUTHOR_NAME,
        "site_name": SITE_NAME,
        "tagline": SITE_TAGLINE,
        "canonical": absolute_url(page["path"]),
        "social_image": absolute_url(preview_path(page)),
        "social_image_alt": html.escape(preview_title(page)),
        "og_type": "article" if is_doc else "website",
        "article_meta": render_article_meta(page) if is_doc else "",
        "robots": "noindex, follow" if page.get("noindex") else "index, follow, max-image-preview:large",
        "extra_head": render_extra_head(page),
        "structured_data": render_structured_data(site, page, body),
        "layout": page["layout"],
        "section": section,
        "tabs": render_tabs(section),
        "about_action": render_about_action(section),
        "sidebar": render_sidebar(site, page) if is_doc else "",
        "breadcrumbs": render_breadcrumbs(site, page),
        "page_meta": render_page_meta(page, body) if is_doc else "",
        "content": body,
        "official_links": render_official_links(page),
        "related": render_related(site, page),
        "pager": render_pager(site, page) if is_doc else "",
        "toc": render_toc(headings) if is_doc and len(headings) > 1 else "",
        "repository": REPOSITORY_URL,
        "year": str(date.today().year),
    }
    rendered = site["layout"]
    for key, value in replacements.items():
        rendered = rendered.replace("{{" + key + "}}", value)
    return rendered


def expand_list_markers(site, body):
    for marker, renderer_name in LIST_MARKERS.items():
        if marker in body:
            body = body.replace(marker, globals()[renderer_name](site))
    return body


def link_figure_images(body):
    def wrap(match):
        image_tag = match.group(1)
        source = dict(ATTRIBUTE_PATTERN.findall(image_tag)).get("src", "")
        return (f'<figure class="figure"><a class="figure-frame" href="{source}" target="_blank" rel="noopener" '
                f'title="Open the full-size image">{image_tag}</a>')
    return re.sub(r'<figure class="figure">\s*(<img\b[^>]*>)', wrap, body)


def absolute_url(path):
    return f"{SITE_URL}/{path}"


def wrap_tables(body):
    return TABLE_PATTERN.sub(lambda match: f'<div class="table-wrap">{match.group(0)}</div>', body)


def plain_text(markup):
    without_tags = TAG_PATTERN.sub(" ", markup)
    return WHITESPACE_PATTERN.sub(" ", html.unescape(without_tags)).strip()


def is_indexed(page):
    return not page.get("noindex")


def find_navigation_group(site, page):
    return next((group for group in site["navigation"]
                 if any(path == page["path"] for path, _label in group["items"])), None)


def section_of(site, page):
    group = find_navigation_group(site, page)
    return group["section"] if group else page.get("section", "")


def render_tabs(current_section):
    return "".join(render_tab(tab, current_section) for tab in SITE_TABS)


def render_tab(tab, current_section):
    classes = [name for name, is_set in (("is-secondary", tab.get("is_secondary")),
                                         ("nav-group-start", tab.get("starts_group")),
                                         ("nav-about", tab.get("is_about"))) if is_set]
    class_attribute = f' class="{" ".join(classes)}"' if classes else ""
    is_current = current_section == tab["section"] or current_section in tab.get("covers_sections", ())
    current_attribute = ' aria-current="true"' if is_current else ""
    return f'<a{class_attribute} href="/{tab["path"]}"{current_attribute}>{html.escape(tab["label"])}</a>'


def render_about_action(current_section):
    about_tab = next(tab for tab in SITE_TABS if tab.get("is_about"))
    current_attribute = ' aria-current="true"' if about_tab["section"] == current_section else ""
    return (f'<a class="header-about" href="/{about_tab["path"]}"{current_attribute}>'
            f'{html.escape(about_tab["label"])}</a>')


def render_extra_head(page):
    stylesheets = [f'  <link rel="stylesheet" href="/{path}">' for path in page.get("stylesheets", [])]
    modules = [f'  <script type="module" src="/{path}"></script>' for path in page.get("modules", [])]
    return "\n".join(stylesheets + modules)


def render_article_meta(page):
    return (f'  <meta property="article:published_time" content="{page["published"]}">\n'
            f'  <meta property="article:modified_time" content="{page["modified"]}">\n'
            f'  <meta property="article:author" content="{AUTHOR_NAME}">')


def render_sidebar(site, page):
    current_group = find_navigation_group(site, page)
    groups = [render_sidebar_group(group, page, group is current_group) for group in site["navigation"]]
    return f'    <aside class="sidebar" aria-label="Sections">{"".join(groups)}</aside>'


def render_sidebar_group(group, page, is_current):
    title = (f'<h2 class="nav-group-title"><a href="/{group["landing"]}">{html.escape(group["title"])}</a>'
             f'<span class="nav-group-count">{len(group["items"])}</span></h2>')
    if not is_current:
        return f'<div class="nav-group is-collapsed">{title}</div>'
    items = "".join(render_sidebar_item(path, label, page) for path, label in group["items"])
    return f'<div class="nav-group is-current">{title}<ol>{items}</ol></div>'


def render_sidebar_item(path, label, current_page):
    current_attribute = ' aria-current="page"' if path == current_page["path"] else ""
    return f'<li><a href="/{path}"{current_attribute}>{html.escape(label)}</a></li>'


def breadcrumb_trail(site, page):
    if page["path"] in ROOT_PAGES:
        return []
    trail = [("Home", "")]
    segments = page["path"].strip("/").split("/")
    for depth in range(2, len(segments)):
        ancestor_path = "/".join(segments[:depth]) + "/"
        ancestor = site["pages_by_path"].get(ancestor_path)
        if ancestor:
            trail.append((ancestor["nav_label"], ancestor_path))
    trail.append((page["nav_label"], page["path"]))
    return trail


def render_breadcrumbs(site, page):
    trail = breadcrumb_trail(site, page)
    if not trail:
        return ""
    *ancestors, (current_label, _current_path) = trail
    links = "".join(f'<li><a href="/{path}">{html.escape(label)}</a></li>' for label, path in ancestors)
    return (f'      <nav class="breadcrumbs" aria-label="Breadcrumb"><ol>{links}'
            f'<li aria-current="page">{html.escape(current_label)}</li></ol></nav>')


def reading_minutes(body):
    prose_without_code = CODE_BLOCK_PATTERN.sub(" ", body)
    word_count = len(plain_text(prose_without_code).split())
    return max(1, math.ceil(word_count / READING_WORDS_PER_MINUTE))


def render_page_meta(page, body):
    updated = date.fromisoformat(page["modified"]).strftime("%-d %B %Y")
    return (f'      <p class="page-meta"><span>{reading_minutes(body)} min read</span>'
            f'<span>Updated <time datetime="{page["modified"]}">{updated}</time></span></p>')


def render_official_links(page):
    official_links = page.get("official_links", [])
    if not official_links:
        return ""
    return (f'      <section class="official-links" aria-labelledby="official-title">'
            f'<h2 id="official-title">Go deeper in the official documentation</h2>'
            f'{render_link_cards(official_links)}</section>')


def render_link_cards(links):
    cards = "".join(
        f'<li><a class="official-card" href="{html.escape(url)}" rel="noopener external">'
        f'<small>{html.escape(url_host(url))}</small><strong>{html.escape(label)}</strong>'
        f'<span>{html.escape(summary)}</span></a></li>'
        for label, url, summary in links
    )
    return f'<ul class="official-grid">{cards}</ul>'


def url_host(url):
    return url.split("//", 1)[1].split("/", 1)[0].removeprefix("www.")


def render_related(site, page):
    related_paths = page.get("related", [])
    if not related_paths:
        return ""
    cards = "".join(render_page_card(site["pages_by_path"][path]) for path in related_paths)
    return (f'      <section class="related" aria-labelledby="related-title"><h2 id="related-title">Keep reading</h2>'
            f'<div class="card-grid">{cards}</div></section>')


def render_page_card(page):
    return (f'<a class="doc-card" href="/{page["path"]}"><strong>{html.escape(page["nav_label"])}</strong>'
            f'<span>{html.escape(page["description"])}</span></a>')


def render_pager(site, page):
    group = find_navigation_group(site, page)
    if not group:
        return ""
    group_pages = [site["pages_by_path"][path] for path, _label in group["items"]]
    position = next(index for index, candidate in enumerate(group_pages) if candidate["path"] == page["path"])
    links = []
    if position > 0:
        links.append(render_pager_link(group_pages[position - 1], "Previous", "is-previous", "prev"))
    if position < len(group_pages) - 1:
        links.append(render_pager_link(group_pages[position + 1], "Next", "is-next", "next"))
    return f'      <nav class="pager" aria-label="Previous and next">{"".join(links)}</nav>'


def render_pager_link(page, direction, modifier, relation):
    return (f'<a class="pager-link {modifier}" href="/{page["path"]}" rel="{relation}">'
            f'<span class="pager-direction">{direction}</span>'
            f'<span class="pager-title">{html.escape(page["nav_label"])}</span></a>')


def render_toc(headings):
    items = "".join(f'<li><a href="#{anchor}">{html.escape(plain_text(text))}</a></li>' for anchor, text in headings)
    return (f'    <aside class="toc-column"><nav class="toc" aria-labelledby="toc-title">'
            f'<h2 id="toc-title">On this page</h2><ul>{items}</ul></nav></aside>')


def render_project_cards(site):
    cards = "".join(render_project_card(project) for project in site["projects"])
    upcoming = ('<article class="project-card is-upcoming"><div class="project-body"><p class="project-kind">Coming next</p>'
                '<h3>More federated JVM projects</h3><p>FedJVM is built to host several projects. Each new one arrives with '
                'the same treatment: a live demo, a design-first tutorial, articles on the Java ideas behind it '
                'and its full source to browse on the site.</p>'
                f'<div class="project-links"><a class="button button-secondary" href="{REPOSITORY_URL}" rel="noopener">'
                'Follow on GitHub</a></div></div></article>')
    return f'<div class="project-grid">{cards}{upcoming}</div>'


def render_project_card(project):
    tags = "".join(f"<li>{html.escape(tag)}</li>" for tag in project["tags"])
    links = "".join(f'<a class="button button-secondary" href="/{path}">{html.escape(label)}</a>'
                    for label, path in project["links"])
    return (f'<article class="project-card"><div class="project-body">'
            f'<p class="project-kind">{html.escape(project["kind"])}</p>'
            f'<h3><a href="/{project["page"]}">{html.escape(project["name"])}</a></h3>'
            f'<p class="project-tagline">{html.escape(project["tagline"])}</p>'
            f'<p>{html.escape(project["description"])}</p><ul class="project-tags">{tags}</ul>'
            f'<div class="project-links"><a class="button" href="/{project["page"]}">Open {html.escape(project["name"])}</a>'
            f'{links}</div></div></article>')


def render_article_list(site):
    return render_group_list(site, "articles")


def render_tutorial_list(site):
    return render_group_list(site, "tutorials")


def render_java_list(site):
    return render_group_list(site, "java")


def render_latest_reading(site):
    columns = []
    for group in site["navigation"]:
        links = "".join(f'<li><a href="/{path}">{html.escape(label)}</a></li>' for path, label in group["items"])
        columns.append(f'<div class="reading-column"><h3><a href="/{group["landing"]}">{html.escape(group["title"])}'
                       f'</a></h3><p>{html.escape(group["summary"])}</p><ol>{links}</ol></div>')
    return f'<div class="reading-columns">{"".join(columns)}</div>'


def render_group_list(site, section):
    group = next(group for group in site["navigation"] if group["section"] == section)
    items = "".join(
        f'<li><a class="article-list-item" href="/{path}"><span class="article-list-meta">'
        f'{render_list_meta(section, position, site["pages_by_path"][path])}</span>'
        f'<h2>{html.escape(site["pages_by_path"][path]["nav_label"])}</h2>'
        f'<p>{html.escape(site["pages_by_path"][path]["description"])}</p></a></li>'
        for position, (path, _label) in enumerate(group["items"], start=1)
    )
    list_tag = "ol" if section == "tutorials" else "ul"
    return f'<{list_tag} class="article-list is-grid">{items}</{list_tag}>'


def render_list_meta(section, position, page):
    minutes = reading_minutes(page["body"])
    if section == "tutorials":
        return f"Lesson {position} · {minutes} min"
    return f"{minutes} min read"


def render_official_resources(site):
    groups = site["resource_groups"]
    contents = "".join(f'<li><a href="#{group["id"]}">{html.escape(group["title"])}</a></li>' for group in groups)
    sections = "".join(
        f'<h2 id="{group["id"]}">{html.escape(group["title"])}</h2>'
        f'<p>{html.escape(group["lead"])}</p>{render_link_cards(group["links"])}'
        for group in groups
    )
    return f'<nav class="resource-contents" aria-label="Resource groups"><ul>{contents}</ul></nav>{sections}'


def render_structured_data(site, page, body):
    graph = [website_schema(), organization_schema()]
    trail = breadcrumb_trail(site, page)
    if len(trail) > 1:
        graph.append(breadcrumb_schema(trail))
    graph.extend(page_schemas(site, page, body))
    faq = faq_schema(body)
    if faq:
        graph.append(faq)
    payload = json.dumps({"@context": "https://schema.org", "@graph": graph}, indent=2, ensure_ascii=False)
    safe_payload = payload.replace("</", "<\\/")
    return f'  <script type="application/ld+json">\n{safe_payload}\n  </script>'


def page_schemas(site, page, body):
    projects_by_page = {project["page"]: project for project in site["projects"]}
    if page["path"] == "":
        return [project_list_schema(site["projects"])]
    if page["path"] in projects_by_page:
        return [project_schema(projects_by_page[page["path"]])]
    if page["layout"] == DOC_LAYOUT:
        return [article_schema(site, page, body)]
    if page["path"] == f"{PAGES_DIRECTORY_NAME}/java-resources/":
        return [resource_list_schema(site["resource_groups"])]
    if page["path"] == f"{PAGES_DIRECTORY_NAME}/about/":
        return [profile_schema(page)]
    collection = collection_schema(site, page)
    return [collection] if collection else [web_page_schema(page)]


def website_schema():
    return {"@type": "WebSite", "@id": f"{absolute_url('')}#website", "name": SITE_NAME, "url": absolute_url(""),
            "description": f"{SITE_NAME}: {SITE_TAGLINE}", "inLanguage": "en",
            "publisher": {"@id": f"{absolute_url('')}#organization"}}


def organization_schema():
    return {"@type": "Organization", "@id": f"{absolute_url('')}#organization", "name": SITE_NAME,
            "url": absolute_url(""), "logo": absolute_url(LOGO_PATH), "sameAs": [REPOSITORY_URL]}


def author_schema():
    return {"@type": "Person", "name": AUTHOR_NAME, "url": absolute_url(f"{PAGES_DIRECTORY_NAME}/about/"),
            "sameAs": AUTHOR_LINKS}


def breadcrumb_schema(trail):
    return {"@type": "BreadcrumbList", "itemListElement": [
        {"@type": "ListItem", "position": position, "name": label, "item": absolute_url(path)}
        for position, (label, path) in enumerate(trail, start=1)
    ]}


def web_page_schema(page):
    return {"@type": "WebPage", "name": page["title"], "url": absolute_url(page["path"]),
            "description": page["description"], "isPartOf": {"@id": f"{absolute_url('')}#website"},
            "dateModified": page["modified"]}


def project_schema(project):
    schema = {
        "@type": "SoftwareSourceCode",
        "@id": f"{absolute_url(project['page'])}#software",
        "name": project["name"],
        "url": absolute_url(project["page"]),
        "description": project["description"],
        "codeRepository": f"{REPOSITORY_URL}/tree/main/{project['source_directory']}",
        "image": absolute_url(SOCIAL_IMAGE_PATH),
        "isPartOf": {"@id": f"{absolute_url('')}#website"},
        "author": author_schema(),
    }
    schema.update(project["schema"])
    return schema


def project_list_schema(projects):
    return {"@type": "ItemList", "name": f"{SITE_NAME} projects", "itemListElement": [
        {"@type": "ListItem", "position": position, "url": absolute_url(project["page"]), "name": project["name"]}
        for position, project in enumerate(projects, start=1)
    ]}


def article_schema(site, page, body):
    group = find_navigation_group(site, page)
    schema = {
        "@type": "TechArticle",
        "headline": page["nav_label"],
        "name": page["title"],
        "description": page["description"],
        "url": absolute_url(page["path"]),
        "mainEntityOfPage": absolute_url(page["path"]),
        "image": [image_object(image) for image in page_images(page)],
        "inLanguage": "en",
        "datePublished": page["published"],
        "dateModified": page["modified"],
        "timeRequired": f"PT{reading_minutes(body)}M",
        "isPartOf": {"@id": f"{absolute_url('')}#website"},
        "author": author_schema(),
        "publisher": {"@id": f"{absolute_url('')}#organization"},
        "keywords": ", ".join(page.get("keywords", [])),
        "about": [{"@type": "ComputerLanguage", "name": "Java", "url": "https://openjdk.org/"}],
        "proficiencyLevel": "Intermediate",
    }
    if group and group["section"] == "java":
        schema["proficiencyLevel"] = "Beginner"
    if group and group["section"] == "tutorials":
        schema["learningResourceType"] = "Tutorial"
    if page.get("official_links"):
        schema["citation"] = [url for _label, url, _summary in page["official_links"]]
    return schema


def collection_schema(site, page):
    group = next((group for group in site["navigation"] if group["landing"] == page["path"]), None)
    if not group:
        return None
    return {"@type": "CollectionPage", "name": page["title"], "url": absolute_url(page["path"]),
            "description": page["description"], "isPartOf": {"@id": f"{absolute_url('')}#website"},
            "mainEntity": {"@type": "ItemList", "itemListElement": [
                {"@type": "ListItem", "position": position, "url": absolute_url(path), "name": label}
                for position, (path, label) in enumerate(group["items"], start=1)
            ]}}


def resource_list_schema(groups):
    links = [link for group in groups for link in group["links"]]
    return {"@type": "ItemList", "name": "Official Java resources", "itemListElement": [
        {"@type": "ListItem", "position": position, "name": label, "url": url, "description": summary}
        for position, (label, url, summary) in enumerate(links, start=1)
    ]}


def profile_schema(page):
    person = author_schema()
    person["knowsAbout"] = ["Java", "JVM", "Spring Boot", "Distributed systems", "Game servers", "Software design"]
    return {"@type": "ProfilePage", "name": page["title"], "url": absolute_url(page["path"]), "mainEntity": person}


def faq_schema(body):
    entries = FAQ_ENTRY_PATTERN.findall(body)
    if not entries:
        return None
    return {"@type": "FAQPage", "mainEntity": [
        {"@type": "Question", "name": plain_text(question),
         "acceptedAnswer": {"@type": "Answer", "text": plain_text(answer)}}
        for question, answer in entries
    ]}


def refuse_manifest_problems(site):
    problems = []
    for page in site["pages"]:
        problems.extend(page_manifest_problems(site, page))
    navigated = {path for group in site["navigation"] for path, _label in group["items"]}
    for page in site["pages"]:
        if page["layout"] == DOC_LAYOUT and page["path"] not in navigated:
            problems.append(f"{page['path']} uses the doc layout but is not in the navigation")
    for group in site["navigation"]:
        problems.extend(f"navigation lists unknown page {path}" for path, _label in group["items"]
                        if path not in site["pages_by_path"])
    all_links = [link for group in site["resource_groups"] for link in group["links"]]
    all_links += [link for page in site["pages"] for link in page.get("official_links", [])]
    problems.extend(f"official link must use https: {url}" for _label, url, _summary in all_links
                    if not url.startswith("https://"))
    problems.extend(duplicate_problems(site["pages"], "title"))
    problems.extend(duplicate_problems(site["pages"], "description"))
    if problems:
        raise SystemExit("site manifest problems:\n  " + "\n  ".join(problems))


def page_manifest_problems(site, page):
    problems = []
    path = page["path"]
    if path not in ROOT_PAGES and not (path.startswith(f"{PAGES_DIRECTORY_NAME}/") and path.endswith("/")):
        problems.append(f"{path} must live under {PAGES_DIRECTORY_NAME}/ and end with /")
    if page["layout"] not in LAYOUTS:
        problems.append(f"{path} has unknown layout {page['layout']}")
    low, high = DESCRIPTION_LENGTH_RANGE
    if is_indexed(page) and not low <= len(page["description"]) <= high:
        problems.append(f"{path} description is {len(page['description'])} characters; keep it within {low}-{high}")
    if is_indexed(page) and len(page["title"]) > MAX_TITLE_LENGTH:
        problems.append(f"{path} title is {len(page['title'])} characters; search results cut titles after about {MAX_TITLE_LENGTH}")
    if len(HEADING_ONE_PATTERN.findall(page["body"])) != 1:
        problems.append(f"{path} must have exactly one <h1>")
    for image_tag in IMAGE_TAG_PATTERN.findall(page["body"]):
        attributes = dict(ATTRIBUTE_PATTERN.findall(image_tag))
        missing = [name for name in ("alt", "width", "height") if not attributes.get(name)]
        if missing and "aria-hidden" not in image_tag and attributes.get("alt") != "":
            problems.append(f"{path} has an image without {', '.join(missing)}: {attributes.get('src')}")
    if HTML_COMMENT_PATTERN.search(page["body"]):
        problems.append(f"{path} contains an HTML comment")
    problems.extend(f"{path} relates to unknown page {related}" for related in page.get("related", [])
                    if related not in site["pages_by_path"])
    return problems


def duplicate_problems(pages, field):
    paths_by_value = {}
    for page in pages:
        if is_indexed(page):
            paths_by_value.setdefault(page[field], []).append(page["path"] or "/")
    return [f"pages share a {field}: {', '.join(paths)}" for paths in paths_by_value.values() if len(paths) > 1]


def refuse_rendered_problems(site, rendered_pages):
    known_targets = known_link_targets(rendered_pages)
    problems = set()
    for page_path, rendered in rendered_pages.items():
        label = page_path or "index.html"
        for target in INTERNAL_LINK_PATTERN.findall(rendered):
            if target not in known_targets:
                problems.add(f"{label} links to missing /{target}")
        for token in UNEXPANDED_TOKEN_PATTERN.findall(rendered):
            problems.add(f"{label} has an unexpanded token {token}")
    if problems:
        raise SystemExit("rendered site problems:\n  " + "\n  ".join(sorted(problems)))


def known_link_targets(rendered_pages):
    static_targets = {f"{PAGES_DIRECTORY_NAME}/{path.relative_to(STATIC_SOURCE).as_posix()}"
                      for path in STATIC_SOURCE.rglob("*") if path.is_file()}
    generated = {"sitemap.xml", "robots.txt", SEARCH_INDEX_PATH, CODE_BUNDLE_PATH}
    return set(rendered_pages) | static_targets | generated


def refuse_broken_module_imports():
    broken = []
    for script in PAGES_DIRECTORY.rglob("*.js"):
        for match in MODULE_IMPORT_PATTERN.finditer(script.read_text()):
            target = match.group(1) or match.group(2)
            if not (OUTPUT_DIRECTORY / target).is_file():
                broken.append(f"{script.relative_to(OUTPUT_DIRECTORY)} imports missing /{target}")
    if broken:
        raise SystemExit("broken module imports:\n  " + "\n  ".join(broken))


def write_page(path, rendered):
    target = OUTPUT_DIRECTORY / path / "index.html" if path == "" or path.endswith("/") else OUTPUT_DIRECTORY / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(rendered)


def preview_path(page):
    if page["path"] == "":
        slug = "home"
    elif page["path"] == "404.html":
        slug = "not-found"
    else:
        slug = page["path"].removeprefix(f"{PAGES_DIRECTORY_NAME}/").strip("/").replace("/", "-")
    return f"{PREVIEWS_PATH}/{slug}.jpg"


def preview_title(page):
    match = HEADING_ONE_TEXT_PATTERN.search(page["body"])
    return plain_text(match.group(1)) if match else page["nav_label"]


def preview_kicker(site, page):
    group = find_navigation_group(site, page)
    if group and group["section"] == "tutorials":
        position = [path for path, _label in group["items"]].index(page["path"]) + 1
        return f"{group['title']} · lesson {position}"
    if group:
        return group["title"]
    return page.get("preview_kicker") or SECTION_KICKERS.get(section_of(site, page), SITE_NAME)


def draw_preview_images(site):
    java = shutil.which("java")
    if not java:
        raise SystemExit("a JDK is needed to draw link preview images: install JDK 21+ so `java` is on PATH")
    rows = []
    for page in site["pages"]:
        fields = [str(OUTPUT_DIRECTORY / preview_path(page)), preview_kicker(site, page), preview_title(page),
                  page["description"], f"{PREVIEW_SITE_HOST}/{page['path']}".rstrip("/")]
        rows.append("\t".join(WHITESPACE_PATTERN.sub(" ", field).strip() for field in fields))
    with tempfile.TemporaryDirectory() as scratch:
        manifest = Path(scratch) / "preview-cards.tsv"
        manifest.write_text("\n".join(rows) + "\n")
        subprocess.run([java, "-Djava.awt.headless=true", str(PREVIEW_RENDERER), str(manifest)], check=True, cwd=REPO_ROOT)
    missing = [page["path"] or "/" for page in site["pages"] if not (OUTPUT_DIRECTORY / preview_path(page)).is_file()]
    if missing:
        raise SystemExit("preview images were not drawn for:\n  " + "\n  ".join(missing))


def write_search_index(site):
    entries = []
    for page in site["pages"]:
        if not is_indexed(page):
            continue
        page_url = f"/{page['path']}"
        context = search_context(site, page)
        entries.append({"title": page["nav_label"], "url": page_url, "context": context,
                        "text": page["description"], "keywords": " ".join(page.get("keywords", []))})
        entries.extend({"title": plain_text(heading), "url": f"{page_url}#{anchor}", "context": page["nav_label"],
                        "text": ""} for anchor, heading in HEADING_PATTERN.findall(page["body"]))
    payload = json.dumps(entries, ensure_ascii=False, separators=(",", ":"))
    (OUTPUT_DIRECTORY / SEARCH_INDEX_PATH).write_text(payload)


def write_code_bundle():
    files = [{"path": relative_path, "content": (KEYSTONE_SOURCE / relative_path).read_text()}
             for relative_path in keystone_source_paths()]
    payload = json.dumps({"browseUrl": CODE_BROWSE_URL, "files": files}, ensure_ascii=False, separators=(",", ":"))
    (OUTPUT_DIRECTORY / CODE_BUNDLE_PATH).write_text(payload)


def keystone_source_paths():
    tracked = run_git(["ls-files", "--", KEYSTONE_SOURCE_DIRECTORY_NAME])
    if tracked is None:
        raise SystemExit(f"git is needed to list the tracked files under {KEYSTONE_SOURCE_DIRECTORY_NAME}/")
    prefix = f"{KEYSTONE_SOURCE_DIRECTORY_NAME}/"
    return sorted(line.removeprefix(prefix) for line in tracked.splitlines()
                  if (REPO_ROOT / line).is_file())


def search_context(site, page):
    group = find_navigation_group(site, page)
    return group["title"] if group else SITE_NAME


def write_sitemap(site):
    entries = "".join(
        f"  <url>\n    <loc>{absolute_url(page['path'])}</loc>\n    <lastmod>{page['modified']}</lastmod>\n"
        f"    <priority>{page.get('priority', DEFAULT_SITEMAP_PRIORITY)}</priority>\n{render_sitemap_images(page)}  </url>\n"
        for page in sorted(site["pages"], key=lambda page: page["path"]) if is_indexed(page)
    )
    sitemap = ('<?xml version="1.0" encoding="UTF-8"?>\n'
               '<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9" '
               'xmlns:image="http://www.google.com/schemas/sitemap-image/1.1">\n' + entries + "</urlset>\n")
    (OUTPUT_DIRECTORY / "sitemap.xml").write_text(sitemap)


def render_sitemap_images(page):
    return "".join(f"    <image:image><image:loc>{html.escape(absolute_url(image['src'].lstrip('/')))}</image:loc></image:image>\n"
                   for image in page_images(page))


def write_robots():
    (OUTPUT_DIRECTORY / "robots.txt").write_text(f"User-agent: *\nAllow: /\n\nSitemap: {absolute_url('sitemap.xml')}\n")


def source_dates(sources):
    today = date.today().isoformat()
    changed = uncommitted_files()
    dates = {}
    for source in sources:
        modified = today if source.resolve() in changed else last_commit_date(source) or today
        published = first_commit_date(source) or modified
        dates[source] = (modified, published)
    return dates


def uncommitted_files():
    output = run_git(["status", "--porcelain", "--untracked-files=all", "--", str(PAGES_SOURCE)])
    if output is None:
        return set()
    return {(REPO_ROOT / line[3:].split(" -> ")[-1].strip('"')).resolve() for line in output.splitlines() if line}


def last_commit_date(source):
    return run_git(["log", "-1", "--format=%cs", "--", str(source)])


def first_commit_date(source):
    output = run_git(["log", "--diff-filter=A", "--follow", "--format=%cs", "--", str(source)])
    return output.splitlines()[-1] if output else None


def run_git(arguments):
    try:
        result = subprocess.run(["git", *arguments], cwd=REPO_ROOT, capture_output=True, text=True, check=True)
    except (OSError, subprocess.CalledProcessError):
        return None
    return result.stdout.strip() or None


if __name__ == "__main__":
    build_site()
