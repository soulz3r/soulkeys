"""Shared imports and repository-root context for prepared-layout checks."""

from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

base = Path(__file__).resolve().parents[2]
