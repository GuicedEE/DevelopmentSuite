from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

import quality


class MarkdownQualityTest(unittest.TestCase):
    def setUp(self):
        self.methods = {"regression": "MarkdownTest#renderContract", "boundary": "MarkdownTest#emptyInput"}
        self.baseline = {"MarkdownTest#existing": ("passed", None)}
        self.green = {**self.baseline, **dict.fromkeys(self.methods.values(), ("passed", None))}
        self.red = {**self.green, self.methods["regression"]: ("failure", "org.opentest4j.AssertionFailedError")}

    def test_new_assertion_and_boundary_required(self):
        quality.verify_regression(self.baseline, self.red, self.green, self.methods, 1)
        for override in [("error", "java.lang.NullPointerException"), ("skipped", None), ("passed", None)]:
            with self.subTest(override=override), self.assertRaises(RuntimeError):
                altered = {**self.red, self.methods["regression"]: override}
                quality.verify_regression(self.baseline, altered, self.green, self.methods, 1)
        with self.assertRaises(RuntimeError):
            incomplete = self.green.copy()
            del incomplete[self.methods["boundary"]]
            quality.verify_regression(self.baseline, self.red, incomplete, self.methods, 1)

    def test_empty_surefire_results_fail(self):
        with TemporaryDirectory() as directory, self.assertRaises(RuntimeError):
            quality.report(Path(directory))

    def test_card_selects_exact_scope_and_distinct_methods(self):
        body = (
            f"## Implementation scope\nEdit `{quality.MAIN}Markdown.java` and `{quality.TEST}`.\n"
            "## Acceptance criteria\n"
            "- Verification profile: `markdown-jvm-renderer`\n"
            "- Regression test: `renderContract`\n"
            "- Boundary test: `emptyInput`\n"
        )
        paths, methods = quality.acceptance(body)
        self.assertEqual(paths, [f"{quality.MAIN}Markdown.java", quality.TEST])
        self.assertTrue(methods["boundary"].endswith("#emptyInput"))
        with self.assertRaises(ValueError):
            quality.acceptance(body.replace("emptyInput", "renderContract"))


if __name__ == "__main__":
    unittest.main()
