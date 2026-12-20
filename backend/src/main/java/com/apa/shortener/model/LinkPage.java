package com.apa.shortener.model;

import java.util.List;

public record LinkPage(List<Link> links, long total) {}
